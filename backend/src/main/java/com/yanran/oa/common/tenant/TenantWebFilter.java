package com.yanran.oa.common.tenant;

import com.yanran.oa.modules.auth.entity.SysAuthToken;
import com.yanran.oa.modules.auth.service.SysAuthTokenService;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.entity.SysRole;
import com.yanran.oa.modules.system.entity.SysUserRole;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.entity.SysUserTenant;
import com.yanran.oa.modules.system.service.SysRoleService;
import com.yanran.oa.modules.system.service.SysTenantService;
import com.yanran.oa.modules.system.service.SysUserService;
import com.yanran.oa.modules.system.service.SysUserRoleService;
import com.yanran.oa.modules.system.service.SysUserTenantService;
import com.yanran.oa.modules.system.support.AccessControlService;
import com.yanran.oa.modules.system.support.TenantIdentityService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 基于后端持久化 token 构建用户与租户上下文，禁止信任前端伪造用户信息。
 */
@Component
public class TenantWebFilter extends OncePerRequestFilter {

    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String TENANT_HEADER = "X-Tenant-Id";
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/login",
            "/api/auth/sms/send",
            "/api/auth/login/mobile-code",
            "/api/auth/login/mobile-password",
            "/api/auth/register",
            "/api/auth/mobile/tenants",
            "/api/auth/miniapp/wechat-mobile",
            "/api/auth/miniapp/bind-mobile",
            "/api/auth/accounts/merge/candidates",
            "/api/auth/accounts/merge",
            "/api/auth/security/slider/challenge",
            "/api/auth/security/slider/verify",
            "/api/system/public-config"
    );

    private final SysAuthTokenService authTokenService;
    private final SysUserService userService;
    private final SysTenantService tenantService;
    private final SysUserTenantService userTenantService;
    private final SysUserRoleService userRoleService;
    private final SysRoleService roleService;
    private final TenantIdentityService tenantIdentityService;

    public TenantWebFilter(
            SysAuthTokenService authTokenService,
            SysUserService userService,
            SysTenantService tenantService,
            SysUserTenantService userTenantService,
            SysUserRoleService userRoleService,
            SysRoleService roleService,
            TenantIdentityService tenantIdentityService
    ) {
        this.authTokenService = authTokenService;
        this.userService = userService;
        this.tenantService = tenantService;
        this.userTenantService = userTenantService;
        this.userRoleService = userRoleService;
        this.roleService = roleService;
        this.tenantIdentityService = tenantIdentityService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            if (isPublicRequest(request)) {
                filterChain.doFilter(request, response);
                return;
            }

            String token = resolveBearerToken(request);
            if (token == null) {
                writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, 401, "登录已失效，请重新登录");
                return;
            }

            Optional<SysAuthToken> tokenOptional = authTokenService.resolveActiveToken(token);
            if (tokenOptional.isEmpty()) {
                writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, 401, "登录凭证无效或已过期");
                return;
            }

            SysAuthToken authToken = tokenOptional.get();
            Long ownerUserId = authToken.getMobileOwnerUserId() == null ? authToken.getUserId() : authToken.getMobileOwnerUserId();
            SysUser owner = ownerUserId == null ? null : TenantContext.callWithoutTenant(() -> userService.getById(ownerUserId));
            if (owner == null || !Boolean.TRUE.equals(owner.getEnabled())) {
                authTokenService.invalidate(token);
                writeAuthError(response, HttpServletResponse.SC_UNAUTHORIZED, 401, "当前账号已被停用或不存在");
                return;
            }

            String rawTenantId = request.getHeader(TENANT_HEADER);
            Long requestedTenantId = normalizeTenantId(rawTenantId);
            if (rawTenantId != null && !rawTenantId.isBlank() && requestedTenantId == null) {
                writeAuthError(response, HttpServletResponse.SC_BAD_REQUEST, 400, "租户参数格式不正确");
                return;
            }
            Long tokenTenantId = tenantIdentityService.normalizeTenantIdentifier(authToken.getTenantId());
            Long effectiveTenantId = requestedTenantId == null ? tokenTenantId : requestedTenantId;
            boolean platformAdminOwner = isPlatformAdminOwner(owner.getId());
            if (!isTenantAccessible(owner, effectiveTenantId, platformAdminOwner)) {
                writeAuthError(response, HttpServletResponse.SC_FORBIDDEN, 403, "无权访问目标租户");
                return;
            }

            SysTenant effectiveTenant = TenantContext.callWithoutTenant(() -> tenantService.getOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysTenant>()
                    .eq(SysTenant::getTenantId, effectiveTenantId)
                    .last("limit 1")));
            if (effectiveTenant == null || !Boolean.TRUE.equals(effectiveTenant.getEnabled())) {
                writeAuthError(response, HttpServletResponse.SC_FORBIDDEN, 403, "目标租户已停用或不存在");
                return;
            }

            SysUser effectiveUser = TenantContext.callWithoutTenant(() -> userService.getOne(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getTenantId, effectiveTenant.getId())
                    .eq(SysUser::getMobileOwnerUserId, owner.getId())
                    .eq(SysUser::getEnabled, true)
                    .last("limit 1")));
            if (effectiveUser == null) {
                writeAuthError(response, HttpServletResponse.SC_FORBIDDEN, 403, "目标租户下无可用账号");
                return;
            }

            UserContext.setUserId(effectiveUser.getId());
            UserContext.setUsername(effectiveUser.getUsername());
            TenantContext.setTenantId(effectiveTenantId);
            authTokenService.touch(authToken.getId());
            filterChain.doFilter(request, response);
        } finally {
            TenantContext.clear();
            UserContext.clear();
        }
    }

    @Override
    protected boolean shouldNotFilterErrorDispatch() {
        return false;
    }

    private boolean isPublicRequest(HttpServletRequest request) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        return PUBLIC_PATHS.stream().anyMatch(path::equals);
    }

    private String resolveBearerToken(HttpServletRequest request) {
        String authorization = request.getHeader(AUTHORIZATION_HEADER);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        String token = authorization.substring(7).trim();
        return token.isEmpty() ? null : token;
    }

    private Long normalizeTenantId(String rawTenantId) {
        if (rawTenantId == null || rawTenantId.isBlank()) {
            return null;
        }
        try {
            return tenantIdentityService.normalizeTenantIdentifier(Long.parseLong(rawTenantId.trim()));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private boolean isTenantAccessible(SysUser owner, Long tenantId, boolean platformAdminOwner) {
        Long ownerUserId = owner == null ? null : owner.getId();
        if (tenantId == null || ownerUserId == null) {
            return false;
        }
        if (Objects.equals(owner.getTenantId(), tenantId) || platformAdminOwner) {
            return true;
        }
        Long count = TenantContext.callWithoutTenant(() -> userTenantService.count(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUserTenant>()
                .eq(SysUserTenant::getUserId, ownerUserId)
                .eq(SysUserTenant::getTenantId, tenantId)
                .eq(SysUserTenant::getEnabled, true)
                .and(w -> w.isNull(SysUserTenant::getExpireTime).or().gt(SysUserTenant::getExpireTime, LocalDateTime.now()))));
        return count != null && count > 0;
    }

    private boolean isPlatformAdminOwner(Long ownerUserId) {
        if (ownerUserId == null) {
            return false;
        }
        List<Long> roleIds = TenantContext.callWithoutTenant(() -> userRoleService.list(
                        new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<SysUserRole>()
                                .eq(SysUserRole::getUserId, ownerUserId)
                                .eq(SysUserRole::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)))
                .stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (roleIds.isEmpty()) {
            return false;
        }
        return TenantContext.callWithoutTenant(() -> roleService.listByIds(roleIds)).stream()
                .filter(role -> Boolean.TRUE.equals(role.getEnabled()))
                .anyMatch(this::isPlatformRole);
    }

    private boolean isPlatformRole(SysRole role) {
        if (role == null) {
            return false;
        }
        String accessLevel = role.getAccessLevel() == null ? "" : role.getAccessLevel().trim().toUpperCase();
        String roleCode = role.getCode() == null ? "" : role.getCode().trim();
        return AccessControlService.ACCESS_LEVEL_PLATFORM_ADMIN.equals(accessLevel)
                || AccessControlService.ROLE_CODE_SUPER_ADMIN.equalsIgnoreCase(roleCode);
    }

    private void writeAuthError(HttpServletResponse response, int status, int code, String message) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"msg\":\"" + escapeJson(message) + "\",\"data\":{}}");
    }

    private String escapeJson(String value) {
        return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
