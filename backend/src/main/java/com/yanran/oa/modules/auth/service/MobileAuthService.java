package com.yanran.oa.modules.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.auth.entity.SysAuthCode;
import com.yanran.oa.modules.auth.entity.SysAuthToken;
import com.yanran.oa.modules.auth.entity.SysTenantInvite;
import com.yanran.oa.modules.auth.entity.SysWechatBinding;
import com.yanran.oa.modules.system.entity.SysDept;
import com.yanran.oa.modules.system.entity.SysPackage;
import com.yanran.oa.modules.system.entity.SysRole;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.entity.SysUserRole;
import com.yanran.oa.modules.system.entity.SysUserTenant;
import com.yanran.oa.modules.system.service.SysDeptService;
import com.yanran.oa.modules.system.service.SysRoleService;
import com.yanran.oa.modules.system.service.SysTenantService;
import com.yanran.oa.modules.system.service.SysUserRoleService;
import com.yanran.oa.modules.system.service.SysUserService;
import com.yanran.oa.modules.system.service.SysUserTenantService;
import com.yanran.oa.modules.system.support.AccessControlService;
import com.yanran.oa.modules.system.support.TenantDefaultRoleService;
import com.yanran.oa.modules.system.support.TenantIdentityService;
import com.yanran.oa.modules.system.support.TenantSubscriptionService;
import com.yanran.oa.modules.system.support.UserMemoryStore;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class MobileAuthService {
    private static final Logger log = LoggerFactory.getLogger(MobileAuthService.class);
    private static final Pattern MOBILE_PATTERN = Pattern.compile("^(\\+?\\d{7,20})$");
    private static final String STATUS_PENDING = "PENDING";
    private static final String STATUS_ACCEPTED = "ACCEPTED";
    private static final String DEFAULT_DEPT_NAME = "默认部门";

    private final SysUserService userService;
    private final SysTenantService tenantService;
    private final SysDeptService deptService;
    private final SysRoleService roleService;
    private final SysUserRoleService userRoleService;
    private final SysUserTenantService userTenantService;
    private final SysAuthCodeService authCodeService;
    private final SysAuthTokenService authTokenService;
    private final SysWechatBindingService wechatBindingService;
    private final SysTenantInviteService tenantInviteService;
    private final AccessControlService accessControlService;
    private final TenantDefaultRoleService tenantDefaultRoleService;
    private final TenantSubscriptionService tenantSubscriptionService;
    private final TenantIdentityService tenantIdentityService;
    private final JdbcTemplate jdbcTemplate;

    public MobileAuthService(
            SysUserService userService,
            SysTenantService tenantService,
            SysDeptService deptService,
            SysRoleService roleService,
            SysUserRoleService userRoleService,
            SysUserTenantService userTenantService,
            SysAuthCodeService authCodeService,
            SysAuthTokenService authTokenService,
            SysWechatBindingService wechatBindingService,
            SysTenantInviteService tenantInviteService,
            AccessControlService accessControlService,
            TenantDefaultRoleService tenantDefaultRoleService,
            TenantSubscriptionService tenantSubscriptionService,
            TenantIdentityService tenantIdentityService,
            JdbcTemplate jdbcTemplate
    ) {
        this.userService = userService;
        this.tenantService = tenantService;
        this.deptService = deptService;
        this.roleService = roleService;
        this.userRoleService = userRoleService;
        this.userTenantService = userTenantService;
        this.authCodeService = authCodeService;
        this.authTokenService = authTokenService;
        this.wechatBindingService = wechatBindingService;
        this.tenantInviteService = tenantInviteService;
        this.accessControlService = accessControlService;
        this.tenantDefaultRoleService = tenantDefaultRoleService;
        this.tenantSubscriptionService = tenantSubscriptionService;
        this.tenantIdentityService = tenantIdentityService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public Map<String, Object> sendSmsCode(String mobile, String bizType, Long tenantId, String tenantCode, String inviteCode) {
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null) {
            return fail("手机号格式不正确");
        }
        return TenantContext.callWithoutTenant(() -> {
            Long targetTenantId = resolveTargetTenantId(tenantId, tenantCode, inviteCode);
            SysAuthCode authCode = new SysAuthCode();
            authCode.setTenantId(targetTenantId == null ? 0L : targetTenantId);
            authCode.setMobile(normalizedMobile);
            authCode.setBizType(normalizeBizType(bizType));
            authCode.setCode(randomSmsCode());
            authCode.setScene("MOCK_SMS");
            authCode.setExpireTime(LocalDateTime.now().plusHours(12));
            authCode.setUsed(false);
            authCodeService.save(authCode);
            return ok(Map.of(
                    "mockCode", authCode.getCode(),
                    "expireInSeconds", 43200,
                    "tenantId", toExternalTenantId(authCode.getTenantId())
            ));
        });
    }

    @Transactional
    public Map<String, Object> loginByMobileCode(String mobile, String code, Long tenantId) {
        Long internalTenantId = toInternalTenantId(tenantId);
        if (tenantId != null && internalTenantId == null) {
            return fail("所选企业下不存在该手机号账号");
        }
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null || isBlank(code)) {
            return fail("手机号或验证码不能为空");
        }
        return TenantContext.callWithoutTenant(() -> {
            String normalizedCode = code.trim();
            if (!hasValidCode(normalizedMobile, normalizedCode)) {
                return fail("验证码错误或已过期");
            }
            List<TenantOption> options = resolveMobileTenantOptions(normalizedMobile, true);
            if (tenantId == null && options.size() > 1) {
                return tenantSelectResponse(options);
            }
            if (!consumeCode(normalizedMobile, normalizedCode)) {
                return fail("验证码已失效，请重新获取");
            }
            return resolveMobileLogin(normalizedMobile, tenantId, true, "登录成功");
        });
    }

    public Map<String, Object> loginByMobilePassword(String mobile, String password, Long tenantId) {
        Long internalTenantId = toInternalTenantId(tenantId);
        if (tenantId != null && internalTenantId == null) {
            return fail("所选企业下不存在该手机号账号");
        }
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null || isBlank(password)) {
            return fail("手机号或密码不能为空");
        }
        return TenantContext.callWithoutTenant(() -> {
            SysUser owner = ensureMobileOwner(normalizedMobile);
            if (owner == null || !Boolean.TRUE.equals(owner.getEnabled()) || !Boolean.TRUE.equals(owner.getLoginEnabled())) {
                if (owner == null && !pendingInvitesByMobile(normalizedMobile).isEmpty()) {
                    return fail("该手机号已被企业邀请，请使用短信验证码登录");
                }
                return fail("手机号或密码错误");
            }
            if (!Objects.equals(owner.getPassword(), password.trim())) {
                return fail("手机号或密码错误");
            }
            List<Map<String, Object>> tenantOptions = accessibleTenantOptionsByOwner(owner.getId());
            if (tenantOptions.isEmpty()) {
                return fail("当前手机号未关联可访问租户");
            }
            if (tenantId == null && tenantOptions.size() > 1) {
                return tenantSelectResponseByMaps(tenantOptions);
            }
            Long selectedTenantId = tenantId == null ? asLong(tenantOptions.get(0).get("tenantId")) : tenantId;
            if (!containsTenantOption(tenantOptions, selectedTenantId)) {
                return fail("所选企业下不存在该手机号账号");
            }
            return authSuccess(owner, selectedTenantId, "登录成功");
        });
    }

    public Map<String, Object> loginByUsernamePassword(String username, String password, Long tenantId) {
        Long internalTenantId = toInternalTenantId(tenantId);
        if (tenantId != null && internalTenantId == null) {
            return fail("所选企业下不存在该账号");
        }
        if (isBlank(username) || isBlank(password)) {
            return fail("账号或密码不能为空");
        }
        String normalizedUsername = username.trim();
        String normalizedPassword = password.trim();
        try {
            return TenantContext.callWithoutTenant(() -> {
                List<SysUser> usernameMatches = enabledUsersByIdentifier(normalizedUsername).stream()
                        .filter(user -> Objects.equals(user.getPassword(), normalizedPassword))
                        .toList();
                if (usernameMatches.isEmpty()) {
                    return fail("账号或密码错误");
                }
                SysUser loginUser = usernameMatches.get(0);
                SysUser owner = ownerByUser(loginUser);
                if (owner == null || !Boolean.TRUE.equals(owner.getEnabled()) || !Boolean.TRUE.equals(owner.getLoginEnabled())) {
                    return fail("该账号已合并或停用，请使用主账号登录");
                }
                List<Map<String, Object>> tenantOptions = accessibleTenantOptionsByOwner(owner.getId());
                if (tenantOptions.isEmpty()) {
                    return fail("当前账号未关联可访问租户");
                }
                if (tenantId == null && tenantOptions.size() > 1) {
                    return tenantSelectResponseByMaps(tenantOptions);
                }
                Long selectedTenantId = tenantId == null ? asLong(tenantOptions.get(0).get("tenantId")) : tenantId;
                if (!containsTenantOption(tenantOptions, selectedTenantId)) {
                    return fail("所选企业下不存在该账号");
                }
                return authSuccess(owner, selectedTenantId, "登录成功");
            });
        } catch (Exception ex) {
            log.error("Username login failed for user={}", normalizedUsername, ex);
            return fail("账号或密码错误");
        }
    }

    @Transactional
    public Map<String, Object> register(
            String mobile,
            String code,
            String realName,
            String password,
            String mode,
            String tenantName,
            String tenantCode,
            Long joinTenantId,
            String joinTenantCode,
            String inviteCode
    ) {
        Long internalJoinTenantId = toInternalTenantId(joinTenantId);
        if (joinTenantId != null && internalJoinTenantId == null) {
            return fail("加入企业时请选择有效企业或邀请码");
        }
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null || isBlank(code) || isBlank(realName)) {
            return fail("手机号、验证码、姓名不能为空");
        }
        return TenantContext.callWithoutTenant(() -> {
            if (!consumeCode(normalizedMobile, code.trim())) {
                return fail("验证码错误或已过期");
            }
            String normalizedMode = isBlank(mode) ? "CREATE" : mode.trim().toUpperCase(Locale.ROOT);
            if ("JOIN".equals(normalizedMode)) {
                return registerJoinExisting(normalizedMobile, realName.trim(), password, internalJoinTenantId, joinTenantCode, inviteCode, tenantCode);
            }
            return registerCreateTenant(normalizedMobile, realName.trim(), password, tenantName, tenantCode);
        });
    }

    @Transactional
    public Map<String, Object> inviteUser(
            Long tenantId,
            String mobile,
            String realName,
            Long deptId,
            List<Long> roleIds,
            Integer expireDays,
            String remark
    ) {
        Long internalTenantId = toInternalTenantId(tenantId);
        String normalizedMobile = normalizeMobile(mobile);
        if (internalTenantId == null || normalizedMobile == null) {
            return fail("租户和手机号不能为空");
        }
        Long normalizedDeptId = normalizeDeptId(deptId);
        return TenantContext.callWithoutTenant(() -> {
            SysTenant tenant = enabledTenantById(internalTenantId);
            if (tenant == null) {
                return fail("租户不存在或已停用");
            }
            if (!accessControlService.canOperateTenantFromCurrentContext(internalTenantId)) {
                return fail("当前租户不可操作");
            }
            List<Long> targetRoleIds = tenantDefaultRoleService.isFirstUserForTenant(internalTenantId)
                    ? tenantDefaultRoleService.suggestedRoleIdsForNewUser(internalTenantId)
                    : (roleIds == null || roleIds.isEmpty() ? tenantDefaultRoleService.suggestedRoleIdsForNewUser(internalTenantId) : roleIds);
            if (normalizedDeptId != null && normalizedDeptId > 0 && deptService.count(new LambdaQueryWrapper<SysDept>()
                    .eq(SysDept::getTenantId, internalTenantId)
                    .eq(SysDept::getId, normalizedDeptId)) == 0) {
                return fail("所属部门不存在");
            }
            String assignmentMessage = accessControlService.validateRoleAssignment(internalTenantId, targetRoleIds);
            if (assignmentMessage != null) {
                return fail(assignmentMessage);
            }
            long validRoleCount = roleService.count(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getTenantId, internalTenantId)
                    .eq(SysRole::getEnabled, true)
                    .in(SysRole::getId, targetRoleIds));
            if (validRoleCount != targetRoleIds.stream().filter(Objects::nonNull).distinct().count()) {
                return fail("角色分配包含无效角色");
            }

            Optional<SysUser> operator = accessControlService.currentUser();
            Long operatorId = operator.map(SysUser::getId).orElse(0L);
            String operatorName = operator
                    .map(this::displayName)
                    .orElse("系统");

            SysUser existing = findUserByTenantAndMobile(internalTenantId, normalizedMobile);
            if (existing != null) {
                existing = ownerByUser(existing);
                if ((existing.getDeptId() == null || existing.getDeptId() <= 0) && normalizedDeptId != null && normalizedDeptId > 0) {
                    existing.setDeptId(normalizedDeptId);
                    userService.updateById(existing);
                }
                ensureUserTenantBinding(existing.getId(), internalTenantId);
                mergeUserRoles(internalTenantId, existing.getId(), targetRoleIds, operatorId, operatorName);
                return ok(Map.of(
                        "directJoined", true,
                        "userId", existing.getId(),
                        "tenantId", internalTenantId
                ));
            }

            SysTenantInvite invite = tenantInviteService.getOne(new LambdaQueryWrapper<SysTenantInvite>()
                    .eq(SysTenantInvite::getTenantId, internalTenantId)
                    .eq(SysTenantInvite::getMobile, normalizedMobile)
                    .eq(SysTenantInvite::getStatus, STATUS_PENDING)
                    .orderByDesc(SysTenantInvite::getId)
                    .last("limit 1"));
            if (invite == null) {
                invite = new SysTenantInvite();
                invite.setTenantId(internalTenantId);
                invite.setMobile(normalizedMobile);
                invite.setInviteCode(randomInviteCode());
                invite.setStatus(STATUS_PENDING);
            }
            invite.setRealName(trimToNull(realName));
            invite.setDeptId(normalizedDeptId);
            invite.setRoleIds(joinRoleIds(targetRoleIds));
            invite.setInvitedBy(operatorId);
            invite.setInvitedByName(operatorName);
            invite.setRemark(trimToNull(remark));
            invite.setExpireTime(LocalDateTime.now().plusDays(expireDays == null || expireDays < 1 ? 7 : expireDays));
            if (invite.getId() == null) {
                tenantInviteService.save(invite);
            } else {
                tenantInviteService.updateById(invite);
            }

            return ok(Map.of(
                    "directJoined", false,
                    "inviteCode", invite.getInviteCode(),
                    "expireTime", String.valueOf(invite.getExpireTime()),
                    "tenantId", internalTenantId
            ));
        });
    }

    public Map<String, Object> tenantOptionsByMobile(String mobile) {
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null) {
            return fail("手机号格式不正确");
        }
        return TenantContext.callWithoutTenant(() -> ok(Map.of(
                "list", resolveMobileTenantOptions(normalizedMobile, true).stream().map(TenantOption::toMap).toList()
        )));
    }

    @Transactional
    public Map<String, Object> miniappLogin(String mobile, Long tenantId, String unionId, String openId, String appId) {
        Long internalTenantId = toInternalTenantId(tenantId);
        if (tenantId != null && internalTenantId == null) {
            return fail("所选企业不可登录");
        }
        return TenantContext.callWithoutTenant(() -> {
            String normalizedUnionId = trimToNull(unionId);
            String normalizedOpenId = trimToNull(openId);
            String normalizedMobile = normalizeMobile(mobile);
            if (normalizedMobile == null) {
                if (normalizedUnionId != null || normalizedOpenId != null) {
                    return wechatLoginByBinding(internalTenantId, normalizedUnionId, normalizedOpenId, appId);
                }
                return fail("手机号格式不正确");
            }
            Map<String, Object> loginResult = resolveMobileLogin(normalizedMobile, internalTenantId, true, "微信手机号登录成功");
            if (!isSuccess(loginResult)) {
                return loginResult;
            }
            if (normalizedUnionId != null || normalizedOpenId != null) {
                String bindError = bindWechatByMobile(normalizedMobile, normalizedUnionId, normalizedOpenId, appId);
                if (bindError != null) {
                    return fail(bindError);
                }
            }
            return loginResult;
        });
    }

    @Transactional
    public Map<String, Object> mergeCandidates(String mobile) {
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null) {
            return fail("手机号格式不正确");
        }
        return TenantContext.callWithoutTenant(() -> {
            List<SysUser> users = usersByMobileAnyStatus(normalizedMobile);
            if (users.size() <= 1) {
                return ok(Map.of(
                        "needMerge", false,
                        "mobile", normalizedMobile,
                        "candidates", users.stream().map(this::userMergeMap).toList()
                ));
            }
            return ok(Map.of(
                    "needMerge", true,
                    "mobile", normalizedMobile,
                    "candidates", users.stream().map(this::userMergeMap).toList()
            ));
        });
    }

    @Transactional
    public Map<String, Object> mergeAccounts(String mobile, Long primaryUserId, List<Long> secondaryUserIds) {
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null) {
            return fail("手机号格式不正确");
        }
        if (primaryUserId == null) {
            return fail("请指定主账号");
        }
        return TenantContext.callWithoutTenant(() -> {
            List<SysUser> candidates = usersByMobileAnyStatus(normalizedMobile);
            if (candidates.isEmpty()) {
                return fail("手机号不存在有效平台用户");
            }
            Set<Long> candidateIds = candidates.stream().map(SysUser::getId).filter(Objects::nonNull).collect(Collectors.toSet());
            if (!candidateIds.contains(primaryUserId)) {
                return fail("主账号不属于该手机号");
            }
            Set<Long> mergeSourceIds = new LinkedHashSet<>();
            if (secondaryUserIds != null) {
                mergeSourceIds.addAll(secondaryUserIds.stream().filter(Objects::nonNull).toList());
            }
            mergeSourceIds.remove(primaryUserId);
            if (mergeSourceIds.isEmpty()) {
                mergeSourceIds.addAll(candidateIds.stream().filter(id -> !Objects.equals(id, primaryUserId)).toList());
            }
            if (mergeSourceIds.isEmpty()) {
                return ok(Map.of("primaryUserId", primaryUserId, "mergedCount", 0));
            }
            if (!candidateIds.containsAll(mergeSourceIds)) {
                return fail("被合并账号必须属于同一手机号");
            }
            SysUser primary = userService.getById(primaryUserId);
            if (primary == null) {
                return fail("主账号不存在");
            }
            mergeUsersToPrimary(primary, mergeSourceIds);
            return ok(Map.of(
                    "primaryUserId", primaryUserId,
                    "mergedCount", mergeSourceIds.size()
            ));
        });
    }

    @Transactional
    public Map<String, Object> bindWechatMobile(String mobile, String unionId, String openId, String appId) {
        String normalizedMobile = normalizeMobile(mobile);
        if (normalizedMobile == null) {
            return fail("手机号格式不正确");
        }
        String normalizedUnionId = trimToNull(unionId);
        String normalizedOpenId = trimToNull(openId);
        if (normalizedUnionId == null && normalizedOpenId == null) {
            return fail("unionId/openId 至少提供一个");
        }
        return TenantContext.callWithoutTenant(() -> {
            String bindError = bindWechatByMobile(normalizedMobile, normalizedUnionId, normalizedOpenId, appId);
            if (bindError != null) {
                return fail(bindError);
            }
            return ok(Map.of("mobile", normalizedMobile));
        });
    }

    private Map<String, Object> registerCreateTenant(String mobile, String realName, String password, String tenantName, String tenantCode) {
        if (isBlank(tenantName)) {
            return fail("创建企业时请输入企业名称");
        }
        SysPackage trialPackage;
        try {
            trialPackage = tenantSubscriptionService.defaultTrialPackage();
        } catch (IllegalStateException exception) {
            return fail(exception.getMessage());
        }
        SysTenant tenant = new SysTenant();
        tenant.setTenantId(tenantIdentityService.generateUniqueExternalTenantId());
        tenant.setName(tenantName.trim());
        tenant.setCode(uniqueTenantCode(tenantCode, tenantName.trim()));
        tenant.setContactName(realName);
        tenant.setContactMobile(mobile);
        tenantSubscriptionService.applyPackageToTenant(
                tenant,
                trialPackage,
                tenantSubscriptionService.resolveExpireTime(trialPackage, null, null),
                "TRIAL_ACTIVE"
        );
        tenant.setEnabled(true);
        tenantService.save(tenant);

        Long tenantId = tenant.getTenantId();
        Long deptId = ensureDefaultDept(tenantId, tenantName.trim());
        TenantDefaultRoleService.DefaultRoleBundle defaultRoles = tenantDefaultRoleService.ensureDefaultRoles(tenantId);
        SysUser user = findUserByTenantAndMobile(tenantId, mobile);
        if (user == null) {
            user = createUserRecord(tenantId, mobile, realName, password, deptId, true);
        }
        SysUser owner = ownerByUser(user);
        ensureUserTenantBinding(owner.getId(), tenantId);
        saveUserRoles(tenantId, owner.getId(), List.of(defaultRoles.adminRole().getId()), owner.getId(), displayName(owner));
        return authSuccess(owner, tenantId, "注册成功");
    }

    private Map<String, Object> registerJoinExisting(
            String mobile,
            String realName,
            String password,
            Long joinTenantId,
            String joinTenantCode,
            String inviteCode,
            String aliasTenantCode
    ) {
        SysTenantInvite invite = resolveInviteForRegister(mobile, joinTenantId, joinTenantCode, inviteCode);
        if (invite != null) {
            try {
                SysUser invitedUser = acceptInvite(invite, realName, password);
                return authSuccess(invitedUser, "注册成功，已加入企业");
            } catch (IllegalStateException exception) {
                return fail(exception.getMessage());
            }
        }

        Long tenantId = joinTenantId;
        if (tenantId == null && !isBlank(joinTenantCode)) {
            SysTenant tenant = tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                    .eq(SysTenant::getTenantId, asLong(joinTenantCode.trim()))
                    .or()
                    .eq(SysTenant::getCode, joinTenantCode.trim())
                    .last("limit 1"));
            tenantId = tenant == null ? null : tenant.getTenantId();
        }
        if (tenantId == null && !isBlank(aliasTenantCode)) {
            SysTenant tenant = tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                    .eq(SysTenant::getTenantId, asLong(aliasTenantCode.trim()))
                    .or()
                    .eq(SysTenant::getCode, aliasTenantCode.trim())
                    .last("limit 1"));
            tenantId = tenant == null ? null : tenant.getTenantId();
        }
        SysTenant tenant = tenantId == null ? null : enabledTenantById(tenantId);
        if (tenant == null) {
            return fail("加入企业时请选择有效企业或邀请码");
        }
        String quotaMessage = accessControlService.quotaExceededMessage(
                tenant.getTenantId(),
                "USER",
                userService.count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getTenantId, tenant.getTenantId())) + 1
        );
        if (quotaMessage != null) {
            return fail(quotaMessage);
        }
        TenantDefaultRoleService.DefaultRoleBundle defaultRoles = tenantDefaultRoleService.ensureDefaultRoles(tenant.getTenantId());

        SysUser existing = findUserByTenantAndMobile(tenant.getTenantId(), mobile);
        if (existing != null) {
            SysUser owner = ownerByUser(existing);
            ensureUserTenantBinding(owner.getId(), tenant.getTenantId());
            mergeUserRoles(tenant.getTenantId(), owner.getId(), List.of(defaultRoles.employeeRole().getId()), owner.getId(), displayName(owner));
            return authSuccess(owner, tenant.getTenantId(), "该手机号已存在，已为您直接登录");
        }

        Long deptId = findRootDeptId(tenant.getTenantId());
        SysUser user = createUserRecord(tenant.getTenantId(), mobile, realName, password, deptId, true);
        SysUser owner = ownerByUser(user);
        saveUserRoles(tenant.getTenantId(), owner.getId(), List.of(defaultRoles.employeeRole().getId()), owner.getId(), displayName(owner));
        return authSuccess(owner, tenant.getTenantId(), "注册成功，已加入企业");
    }

    private Map<String, Object> resolveMobileLogin(String mobile, Long tenantId, boolean allowInviteAutoJoin, String successMessage) {
        List<TenantOption> options = resolveMobileTenantOptions(mobile, allowInviteAutoJoin);
        if (options.isEmpty()) {
            return fail("该手机号未注册，且未收到企业邀请");
        }
        if (tenantId == null && options.size() > 1) {
            return tenantSelectResponse(options);
        }
        Long selectedTenantId = tenantId == null ? options.get(0).tenantId() : tenantId;
        TenantOption selected = options.stream()
                .filter(option -> Objects.equals(option.tenantId(), selectedTenantId))
                .findFirst()
                .orElse(null);
        if (selected == null) {
            return fail("所选企业不可登录");
        }
        if ("USER".equals(selected.source())) {
            SysUser owner = ownerByUser(selected.user());
            return authSuccess(owner, selected.tenantId(), successMessage);
        }
        if (!allowInviteAutoJoin || selected.invite() == null) {
            return fail("所选企业尚未开通该手机号账号");
        }
        try {
            SysUser user = acceptInvite(selected.invite(), null, null);
            return authSuccess(user, "登录成功，已加入企业");
        } catch (IllegalStateException exception) {
            return fail(exception.getMessage());
        }
    }

    private Map<String, Object> wechatLoginByBinding(Long tenantId, String unionId, String openId, String appId) {
        SysWechatBinding binding = resolveWechatBinding(unionId, openId, appId);
        if (binding == null || !Boolean.TRUE.equals(binding.getEnabled())) {
            return failWithCode("WECHAT_NEED_BIND_MOBILE", "该微信未绑定手机号，请先绑定手机号");
        }
        String mobile = normalizeMobile(binding.getMobile());
        if (mobile == null) {
            return fail("微信绑定手机号无效");
        }
        return resolveMobileLogin(mobile, tenantId, true, "微信登录成功");
    }

    private String bindWechatByMobile(String mobile, String unionId, String openId, String appId) {
        SysUser owner = ensureMobileOwner(mobile);
        if (owner == null) {
            return "该手机号未注册，且未收到企业邀请";
        }
        if (unionId == null && openId == null) {
            return null;
        }
        SysWechatBinding byUnion = unionId == null ? null : wechatBindingService.getOne(new LambdaQueryWrapper<SysWechatBinding>()
                .eq(SysWechatBinding::getUnionId, unionId)
                .last("limit 1"));
        if (byUnion != null && !Objects.equals(byUnion.getMobileOwnerUserId(), owner.getId())) {
            return "该手机号已绑定其他微信，禁止覆盖，请更换手机号或使用原微信登录";
        }
        String resolvedAppId = safe(trimToNull(appId));
        if (openId != null) {
            LambdaQueryWrapper<SysWechatBinding> openIdWrapper = new LambdaQueryWrapper<SysWechatBinding>()
                    .eq(SysWechatBinding::getOpenId, openId);
            if (!resolvedAppId.isBlank()) {
                openIdWrapper.eq(SysWechatBinding::getAppId, resolvedAppId);
            }
            SysWechatBinding byOpenId = wechatBindingService.getOne(openIdWrapper.last("limit 1"));
            if (byOpenId != null && !Objects.equals(byOpenId.getMobileOwnerUserId(), owner.getId())) {
                return "该手机号已绑定其他微信，禁止覆盖，请更换手机号或使用原微信登录";
            }
        }

        SysWechatBinding target = byUnion;
        if (target == null && openId != null) {
            LambdaQueryWrapper<SysWechatBinding> targetOpenIdWrapper = new LambdaQueryWrapper<SysWechatBinding>()
                    .eq(SysWechatBinding::getMobileOwnerUserId, owner.getId())
                    .eq(SysWechatBinding::getOpenId, openId);
            if (!resolvedAppId.isBlank()) {
                targetOpenIdWrapper.eq(SysWechatBinding::getAppId, resolvedAppId);
            }
            target = wechatBindingService.getOne(targetOpenIdWrapper.last("limit 1"));
        }
        if (target == null) {
            target = new SysWechatBinding();
            target.setMobileOwnerUserId(owner.getId());
        }
        target.setMobile(mobile);
        target.setUnionId(unionId);
        target.setOpenId(openId);
        target.setAppId(resolvedAppId);
        target.setEnabled(true);
        if (target.getId() == null) {
            wechatBindingService.save(target);
        } else {
            wechatBindingService.updateById(target);
        }
        return null;
    }

    private SysWechatBinding resolveWechatBinding(String unionId, String openId, String appId) {
        if (unionId != null) {
            SysWechatBinding byUnion = wechatBindingService.getOne(new LambdaQueryWrapper<SysWechatBinding>()
                    .eq(SysWechatBinding::getUnionId, unionId)
                    .last("limit 1"));
            if (byUnion != null) {
                return byUnion;
            }
        }
        if (openId == null) {
            return null;
        }
        LambdaQueryWrapper<SysWechatBinding> openIdWrapper = new LambdaQueryWrapper<SysWechatBinding>()
                .eq(SysWechatBinding::getOpenId, openId);
        String normalizedAppId = trimToNull(appId);
        if (normalizedAppId != null) {
            openIdWrapper.eq(SysWechatBinding::getAppId, normalizedAppId);
        }
        return wechatBindingService.getOne(openIdWrapper.last("limit 1"));
    }

    private SysUser ensureMobileOwner(String mobile) {
        List<SysUser> users = usersByMobileAnyStatus(mobile);
        if (users.isEmpty()) {
            return null;
        }
        SysUser owner = users.stream()
                .filter(user -> Objects.equals(user.getMobileOwnerUserId(), user.getId()))
                .sorted(Comparator.comparing(SysUser::getId))
                .findFirst()
                .orElse(users.stream().sorted(Comparator.comparing(SysUser::getId)).findFirst().orElse(null));
        if (owner == null) {
            return null;
        }
        normalizeMobileOwner(users, owner.getId());
        return userService.getById(owner.getId());
    }

    private List<SysUser> usersByMobileAnyStatus(String mobile) {
        return userService.list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getMobile, mobile)
                .orderByAsc(SysUser::getId));
    }

    private void normalizeMobileOwner(List<SysUser> users, Long ownerId) {
        if (users == null || users.isEmpty() || ownerId == null) {
            return;
        }
        for (SysUser user : users) {
            boolean isOwner = Objects.equals(user.getId(), ownerId);
            boolean changed = !Objects.equals(user.getMobileOwnerUserId(), ownerId)
                    || !Objects.equals(user.getLoginEnabled(), isOwner);
            if (!changed) {
                continue;
            }
            user.setMobileOwnerUserId(ownerId);
            user.setLoginEnabled(isOwner);
            userService.updateById(user);
        }
    }

    private List<SysUser> usersByOwner(Long ownerUserId) {
        if (ownerUserId == null) {
            return List.of();
        }
        return userService.list(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getMobileOwnerUserId, ownerUserId)
                .orderByAsc(SysUser::getId));
    }

    private void mergeUsersToPrimary(SysUser primary, Set<Long> sourceUserIds) {
        if (primary == null || sourceUserIds == null || sourceUserIds.isEmpty()) {
            return;
        }
        Set<Long> processed = new LinkedHashSet<>(sourceUserIds);
        processed.remove(primary.getId());
        if (processed.isEmpty()) {
            return;
        }
        Set<Long> affectedUserIds = new LinkedHashSet<>(processed);
        affectedUserIds.add(primary.getId());
        for (Long sourceUserId : processed) {
            migrateUserBusinessData(sourceUserId, primary.getId());
            migrateUserTenantRelations(sourceUserId, primary.getId());
            migrateUserRoles(sourceUserId, primary.getId());
        }
        userService.update(new LambdaUpdateWrapper<SysUser>()
                .in(SysUser::getId, affectedUserIds)
                .set(SysUser::getMobileOwnerUserId, primary.getId()));
        userService.update(new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, primary.getId())
                .set(SysUser::getLoginEnabled, true)
                .set(SysUser::getEnabled, true));
        if (!processed.isEmpty()) {
            userService.update(new LambdaUpdateWrapper<SysUser>()
                    .in(SysUser::getId, processed)
                    .set(SysUser::getLoginEnabled, false)
                    .set(SysUser::getEnabled, false));
            authTokenService.update(new LambdaUpdateWrapper<SysAuthToken>()
                    .in(SysAuthToken::getUserId, processed)
                    .set(SysAuthToken::getActive, false));
        }
        rebindWechatOwner(primary.getId(), processed);
    }

    private void migrateUserTenantRelations(Long sourceUserId, Long targetUserId) {
        List<SysUserTenant> relations = userTenantService.list(new LambdaQueryWrapper<SysUserTenant>()
                .eq(SysUserTenant::getUserId, sourceUserId));
        for (SysUserTenant relation : relations) {
            if (relation.getTenantId() == null) {
                continue;
            }
            SysUserTenant targetRelation = userTenantService.getOne(new LambdaQueryWrapper<SysUserTenant>()
                    .eq(SysUserTenant::getUserId, targetUserId)
                    .eq(SysUserTenant::getTenantId, relation.getTenantId())
                    .last("limit 1"));
            if (targetRelation == null) {
                relation.setId(null);
                relation.setUserId(targetUserId);
                relation.setEnabled(true);
                if (relation.getRelationType() == null || relation.getRelationType().isBlank()) {
                    relation.setRelationType("PERMANENT");
                }
                relation.setExpireTime(null);
                userTenantService.save(relation);
            } else if (!Boolean.TRUE.equals(targetRelation.getEnabled())) {
                targetRelation.setEnabled(true);
                targetRelation.setExpireTime(null);
                userTenantService.updateById(targetRelation);
            }
        }
        userTenantService.update(new LambdaUpdateWrapper<SysUserTenant>()
                .eq(SysUserTenant::getUserId, sourceUserId)
                .set(SysUserTenant::getEnabled, false));
    }

    private void migrateUserRoles(Long sourceUserId, Long targetUserId) {
        List<SysUserRole> relations = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, sourceUserId));
        Set<String> existingKeys = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getUserId, targetUserId))
                .stream()
                .map(item -> item.getTenantId() + ":" + item.getRoleId())
                .collect(Collectors.toCollection(HashSet::new));
        for (SysUserRole relation : relations) {
            if (relation.getTenantId() == null || relation.getRoleId() == null) {
                continue;
            }
            String key = relation.getTenantId() + ":" + relation.getRoleId();
            if (existingKeys.contains(key)) {
                continue;
            }
            relation.setId(null);
            relation.setUserId(targetUserId);
            userRoleService.save(relation);
            existingKeys.add(key);
        }
        userRoleService.remove(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, sourceUserId));
    }

    private void migrateUserBusinessData(Long sourceUserId, Long targetUserId) {
        updateUserIdIfExists("scm_project_member", "user_id", sourceUserId, targetUserId);
        updateUserIdIfExists("wf_process_task", "assignee_user_id", sourceUserId, targetUserId);
        updateUserIdIfExists("wf_process_task", "handled_by", sourceUserId, targetUserId);
        updateUserIdIfExists("wf_process_instance", "starter_id", sourceUserId, targetUserId);
        updateUserIdIfExists("wf_process_cc_record", "recipient_user_id", sourceUserId, targetUserId);
        updateUserIdIfExists("wf_form_record", "created_by", sourceUserId, targetUserId);
        updateUserIdIfExists("scm_project_progress", "created_by", sourceUserId, targetUserId);
        updateUserIdIfExists("scm_project_log", "operator_id", sourceUserId, targetUserId);
    }

    private void rebindWechatOwner(Long targetOwnerUserId, Set<Long> sourceUserIds) {
        if (targetOwnerUserId == null) {
            return;
        }
        Set<Long> ownerIds = new LinkedHashSet<>(sourceUserIds == null ? Set.of() : sourceUserIds);
        ownerIds.add(targetOwnerUserId);
        if (ownerIds.isEmpty()) {
            return;
        }
        wechatBindingService.update(new LambdaUpdateWrapper<SysWechatBinding>()
                .in(SysWechatBinding::getMobileOwnerUserId, ownerIds)
                .set(SysWechatBinding::getMobileOwnerUserId, targetOwnerUserId)
                .set(SysWechatBinding::getEnabled, true));
    }

    private void updateUserIdIfExists(String table, String column, Long sourceUserId, Long targetUserId) {
        if (!tableExists(table) || !columnExists(table, column) || sourceUserId == null || targetUserId == null || Objects.equals(sourceUserId, targetUserId)) {
            return;
        }
        jdbcTemplate.update("UPDATE " + table + " SET " + column + " = ? WHERE " + column + " = ?", targetUserId, sourceUserId);
    }

    private boolean tableExists(String table) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = DATABASE() AND table_name = ?",
                Integer.class,
                table
        );
        return count != null && count > 0;
    }

    private boolean columnExists(String table, String column) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?",
                Integer.class,
                table,
                column
        );
        return count != null && count > 0;
    }

    private Map<String, Object> userMergeMap(SysUser user) {
        if (user == null) {
            return Map.of();
        }
        return Map.of(
                "userId", user.getId() == null ? 0L : user.getId(),
                "tenantId", toExternalTenantId(user.getTenantId()),
                "username", safe(user.getUsername()),
                "realName", safe(user.getRealName()),
                "enabled", Boolean.TRUE.equals(user.getEnabled()),
                "loginEnabled", Boolean.TRUE.equals(user.getLoginEnabled()),
                "mobileOwnerUserId", user.getMobileOwnerUserId() == null ? 0L : user.getMobileOwnerUserId()
        );
    }

    private List<TenantOption> resolveMobileTenantOptions(String mobile, boolean includeInvites) {
        SysUser owner = ensureMobileOwner(mobile);
        LinkedHashMap<Long, TenantOption> collector = new LinkedHashMap<>();
        if (owner != null) {
            accessibleTenantOptionsByOwner(owner.getId()).forEach(item -> {
                Long internalTenantId = asLong(item.get("tenantId"));
                if (internalTenantId != null) {
                    collector.put(internalTenantId, tenantOption(internalTenantId, "USER", owner, null));
                }
            });
        }
        if (includeInvites) {
            pendingInvitesByMobile(mobile).forEach(invite -> collector.putIfAbsent(invite.getTenantId(), tenantOption(invite.getTenantId(), "INVITE", null, invite)));
        }
        return collector.values().stream()
                .sorted(Comparator.comparing(TenantOption::tenantId, Comparator.nullsLast(Long::compareTo)))
                .toList();
    }

    private List<SysUser> enabledUsersByIdentifier(String identifier) {
        if (isBlank(identifier)) {
            return List.of();
        }
        String normalized = identifier.trim();
        String sql = """
                SELECT u.id,
                       u.tenant_id,
                       u.username,
                       u.real_name,
                       u.password,
                       u.mobile,
                       u.mobile_owner_user_id,
                       u.login_enabled,
                       u.email,
                       u.dept_id,
                       u.status,
                       u.enabled,
                       u.deleted,
                       u.create_time,
                       u.update_time
                FROM sys_user u
                INNER JOIN sys_tenant t ON t.tenant_id = u.tenant_id AND t.enabled = 1
                WHERE (u.username = ? OR u.mobile = ? OR u.email = ?)
                  AND u.enabled = 1
                  AND u.login_enabled = 1
                  AND u.deleted = 0
                ORDER BY u.tenant_id ASC, u.id ASC
                """;
        return jdbcTemplate.query(sql, this::mapUserRow, normalized, normalized, normalized);
    }

    private SysUser mapUserRow(ResultSet rs, int rowNum) throws SQLException {
        SysUser user = new SysUser();
        user.setId(readLong(rs, "id"));
        user.setTenantId(readLongOrNull(rs, "tenant_id"));
        user.setUsername(rs.getString("username"));
        user.setRealName(rs.getString("real_name"));
        user.setPassword(rs.getString("password"));
        user.setMobile(rs.getString("mobile"));
        user.setMobileOwnerUserId(readLongOrNull(rs, "mobile_owner_user_id"));
        user.setLoginEnabled(readBoolean(rs, "login_enabled"));
        user.setEmail(rs.getString("email"));
        user.setDeptId(readLongOrNull(rs, "dept_id"));
        user.setStatus(readIntegerOrNull(rs, "status"));
        user.setEnabled(readBoolean(rs, "enabled"));
        user.setDeleted(readIntegerOrNull(rs, "deleted"));
        user.setCreateTime(rs.getTimestamp("create_time") == null ? null : rs.getTimestamp("create_time").toLocalDateTime());
        user.setUpdateTime(rs.getTimestamp("update_time") == null ? null : rs.getTimestamp("update_time").toLocalDateTime());
        return user;
    }

    private Long readLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private Long readLongOrNull(ResultSet rs, String column) throws SQLException {
        String raw = rs.getString(column);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            long value = rs.getLong(column);
            return rs.wasNull() ? null : value;
        }
    }

    private Integer readIntegerOrNull(ResultSet rs, String column) throws SQLException {
        String raw = rs.getString(column);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            int value = rs.getInt(column);
            return rs.wasNull() ? null : value;
        }
    }

    private Boolean readBoolean(ResultSet rs, String column) throws SQLException {
        String raw = rs.getString(column);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        if ("1".equals(raw) || "true".equalsIgnoreCase(raw)) {
            return true;
        }
        if ("0".equals(raw) || "false".equalsIgnoreCase(raw)) {
            return false;
        }
        return rs.getBoolean(column);
    }

    private Set<Long> enabledTenantIds(Collection<Long> tenantIds) {
        if (tenantIds == null || tenantIds.isEmpty()) {
            return Set.of();
        }
        return tenantService.list(new LambdaQueryWrapper<SysTenant>()
                        .in(SysTenant::getTenantId, tenantIds))
                .stream()
                .filter(tenant -> Boolean.TRUE.equals(tenant.getEnabled()))
                .map(SysTenant::getTenantId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private List<SysTenantInvite> pendingInvitesByMobile(String mobile) {
        List<SysTenantInvite> invites = tenantInviteService.list(new LambdaQueryWrapper<SysTenantInvite>()
                .eq(SysTenantInvite::getMobile, mobile)
                .eq(SysTenantInvite::getStatus, STATUS_PENDING)
                .orderByAsc(SysTenantInvite::getTenantId)
                .orderByDesc(SysTenantInvite::getId));
        if (invites.isEmpty()) {
            return List.of();
        }
        LocalDateTime now = LocalDateTime.now();
        Set<Long> enabledTenantIds = enabledTenantIds(invites.stream().map(SysTenantInvite::getTenantId).collect(Collectors.toSet()));
        return invites.stream()
                .filter(invite -> invite.getExpireTime() == null || invite.getExpireTime().isAfter(now))
                .filter(invite -> enabledTenantIds.contains(invite.getTenantId()))
                .toList();
    }

    private boolean consumeCode(String mobile, String code) {
        SysAuthCode authCode = validCodeQuery(mobile, code);
        if (authCode == null) {
            return false;
        }
        authCode.setUsed(true);
        authCode.setUsedTime(LocalDateTime.now());
        authCodeService.updateById(authCode);
        return true;
    }

    private boolean hasValidCode(String mobile, String code) {
        return validCodeQuery(mobile, code) != null;
    }

    private SysAuthCode validCodeQuery(String mobile, String code) {
        return authCodeService.getOne(new LambdaQueryWrapper<SysAuthCode>()
                .eq(SysAuthCode::getMobile, mobile)
                .eq(SysAuthCode::getCode, code)
                .eq(SysAuthCode::getUsed, false)
                .gt(SysAuthCode::getExpireTime, LocalDateTime.now())
                .orderByDesc(SysAuthCode::getId)
                .last("limit 1"));
    }

    private SysUser acceptInvite(SysTenantInvite invite, String realName, String password) {
        SysUser existing = findUserByTenantAndMobile(invite.getTenantId(), invite.getMobile());
        SysUser owner = existing == null ? null : ownerByUser(existing);
        List<Long> inviteRoleIds = parseRoleIds(invite.getRoleIds());
        if (owner == null) {
            boolean firstUser = tenantDefaultRoleService.isFirstUserForTenant(invite.getTenantId());
            List<Long> firstUserRoleIds = firstUser ? tenantDefaultRoleService.suggestedRoleIdsForNewUser(invite.getTenantId()) : List.of();
            String quotaMessage = accessControlService.quotaExceededMessage(
                    invite.getTenantId(),
                    "USER",
                    userService.count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getTenantId, invite.getTenantId())) + 1
            );
            if (quotaMessage != null) {
                throw new IllegalStateException(quotaMessage);
            }
            Long deptId = invite.getDeptId() == null ? findRootDeptId(invite.getTenantId()) : invite.getDeptId();
            String resolvedRealName = firstNonBlank(realName, invite.getRealName(), defaultRealName(invite.getMobile()));
            String resolvedPassword = isBlank(password) ? UserMemoryStore.DEFAULT_PASSWORD : password.trim();
            owner = createUserRecord(invite.getTenantId(), invite.getMobile(), resolvedRealName, resolvedPassword, deptId, true);
            owner = ownerByUser(owner);
            if (firstUser || inviteRoleIds.isEmpty()) {
                inviteRoleIds = firstUser ? firstUserRoleIds : tenantDefaultRoleService.suggestedRoleIdsForNewUser(invite.getTenantId());
            }
            saveUserRoles(invite.getTenantId(), owner.getId(), inviteRoleIds, invite.getInvitedBy(), blankToDefault(invite.getInvitedByName(), "系统"));
        } else if (!inviteRoleIds.isEmpty()) {
            mergeUserRoles(invite.getTenantId(), owner.getId(), inviteRoleIds, invite.getInvitedBy(), blankToDefault(invite.getInvitedByName(), "系统"));
        }
        ensureUserTenantBinding(owner.getId(), invite.getTenantId());
        invite.setStatus(STATUS_ACCEPTED);
        invite.setAcceptedUserId(owner.getId());
        invite.setAcceptedTime(LocalDateTime.now());
        tenantInviteService.updateById(invite);
        return owner;
    }

    private SysUser createUserRecord(Long tenantId, String mobile, String realName, String password, Long deptId, boolean enabled) {
        SysUser owner = mobile == null ? null : ensureMobileOwner(mobile);
        SysUser user = new SysUser();
        user.setTenantId(tenantId);
        user.setDeptId(normalizeDeptId(deptId));
        user.setUsername(generateUsername(tenantId, mobile));
        user.setRealName(realName);
        user.setPassword(isBlank(password) ? UserMemoryStore.DEFAULT_PASSWORD : password.trim());
        user.setMobile(mobile);
        user.setEnabled(enabled);
        user.setLoginEnabled(owner == null);
        user.setDeleted(0);
        userService.save(user);
        if (owner == null) {
            user.setMobileOwnerUserId(user.getId());
            user.setLoginEnabled(true);
            userService.updateById(user);
        } else {
            user.setMobileOwnerUserId(owner.getId());
            userService.updateById(user);
        }
        ensureUserTenantBinding(user.getId(), tenantId);
        if (owner != null) {
            ensureUserTenantBinding(owner.getId(), tenantId);
        }
        return user;
    }

    private Long normalizeDeptId(Long deptId) {
        return deptId == null || deptId <= 0 ? 0L : deptId;
    }

    private void saveUserRoles(Long tenantId, Long userId, List<Long> roleIds, Long operatorId, String operatorName) {
        userRoleService.remove(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getTenantId, tenantId)
                .eq(SysUserRole::getUserId, userId));
        mergeUserRoles(tenantId, userId, roleIds, operatorId, operatorName);
    }

    private void mergeUserRoles(Long tenantId, Long userId, List<Long> roleIds, Long operatorId, String operatorName) {
        if (roleIds == null || roleIds.isEmpty()) {
            return;
        }
        Set<Long> targetRoleIds = new LinkedHashSet<>(roleIds);
        Set<Long> existingRoleIds = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getTenantId, tenantId)
                        .eq(SysUserRole::getUserId, userId))
                .stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<SysUserRole> relations = targetRoleIds.stream()
                .filter(roleId -> !existingRoleIds.contains(roleId))
                .map(roleId -> {
                    SysUserRole relation = new SysUserRole();
                    relation.setTenantId(tenantId);
                    relation.setUserId(userId);
                    relation.setRoleId(roleId);
                    relation.setCreateBy(operatorId == null ? 0L : operatorId);
                    relation.setCreateByName(blankToDefault(operatorName, "系统"));
                    return relation;
                })
                .toList();
        if (!relations.isEmpty()) {
            userRoleService.saveBatch(relations);
        }
    }

    private Long ensureDefaultDept(Long tenantId, String tenantName) {
        Long existingRootDeptId = findRootDeptId(tenantId);
        if (existingRootDeptId != null) {
            return existingRootDeptId;
        }
        SysDept dept = new SysDept();
        dept.setTenantId(tenantId);
        dept.setParentId(0L);
        dept.setName((isBlank(tenantName) ? DEFAULT_DEPT_NAME : tenantName + "总部"));
        dept.setSort(1);
        dept.setEnabled(true);
        dept.setDeleted(0);
        deptService.save(dept);
        return dept.getId();
    }

    private Long findRootDeptId(Long tenantId) {
        SysDept dept = deptService.getOne(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .orderByAsc(SysDept::getParentId)
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId)
                .last("limit 1"));
        return dept == null ? null : dept.getId();
    }

    private SysTenantInvite resolveInviteForRegister(String mobile, Long tenantId, String tenantCode, String inviteCode) {
        if (!isBlank(inviteCode)) {
            SysTenantInvite invite = tenantInviteService.getOne(new LambdaQueryWrapper<SysTenantInvite>()
                    .eq(SysTenantInvite::getInviteCode, inviteCode.trim())
                    .eq(SysTenantInvite::getMobile, mobile)
                    .eq(SysTenantInvite::getStatus, STATUS_PENDING)
                    .last("limit 1"));
            if (invite != null && (invite.getExpireTime() == null || invite.getExpireTime().isAfter(LocalDateTime.now()))) {
                return invite;
            }
        }
        if (tenantId == null && !isBlank(tenantCode)) {
            Long numericTenantCode = asLong(tenantCode.trim());
            SysTenant tenant = tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                    .and(w -> w.eq(numericTenantCode != null, SysTenant::getTenantId, numericTenantCode)
                            .or()
                            .eq(SysTenant::getCode, tenantCode.trim()))
                    .last("limit 1"));
            tenantId = tenant == null ? null : tenant.getTenantId();
        }
        if (tenantId == null) {
            return tenantInviteService.getOne(new LambdaQueryWrapper<SysTenantInvite>()
                    .eq(SysTenantInvite::getMobile, mobile)
                    .eq(SysTenantInvite::getStatus, STATUS_PENDING)
                    .gt(SysTenantInvite::getExpireTime, LocalDateTime.now())
                    .orderByAsc(SysTenantInvite::getTenantId)
                    .orderByDesc(SysTenantInvite::getId)
                    .last("limit 1"));
        }
        return tenantInviteService.getOne(new LambdaQueryWrapper<SysTenantInvite>()
                .eq(SysTenantInvite::getTenantId, tenantId)
                .eq(SysTenantInvite::getMobile, mobile)
                .eq(SysTenantInvite::getStatus, STATUS_PENDING)
                .gt(SysTenantInvite::getExpireTime, LocalDateTime.now())
                .orderByDesc(SysTenantInvite::getId)
                .last("limit 1"));
    }

    private Long resolveTargetTenantId(Long tenantId, String tenantCode, String inviteCode) {
        if (tenantId != null) {
            SysTenant tenant = enabledTenantById(tenantId);
            return tenant == null ? null : tenant.getTenantId();
        }
        if (!isBlank(inviteCode)) {
            SysTenantInvite invite = tenantInviteService.getOne(new LambdaQueryWrapper<SysTenantInvite>()
                    .eq(SysTenantInvite::getInviteCode, inviteCode.trim())
                    .last("limit 1"));
            if (invite != null) {
                return enabledTenantById(invite.getTenantId()) == null ? null : invite.getTenantId();
            }
        }
        if (!isBlank(tenantCode)) {
            Long numericTenantCode = asLong(tenantCode.trim());
            SysTenant tenant = tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                    .and(w -> w.eq(numericTenantCode != null, SysTenant::getTenantId, numericTenantCode)
                            .or()
                            .eq(SysTenant::getCode, tenantCode.trim()))
                    .last("limit 1"));
            if (tenant != null) {
                return tenant.getTenantId();
            }
        }
        return null;
    }

    private SysTenant enabledTenantById(Long tenantId) {
        SysTenant tenant = tenantIdentityService.tenantByExternalId(tenantId);
        return tenant != null && Boolean.TRUE.equals(tenant.getEnabled()) ? tenant : null;
    }

    private SysUser findUserByTenantAndMobile(Long tenantId, String mobile) {
        return userService.getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getMobile, mobile)
                .last("limit 1"));
    }

    private SysUser ownerByUser(SysUser user) {
        if (user == null) {
            return null;
        }
        Long ownerId = user.getMobileOwnerUserId();
        if (ownerId == null || Objects.equals(ownerId, user.getId())) {
            if (user.getMobileOwnerUserId() == null) {
                user.setMobileOwnerUserId(user.getId());
                user.setLoginEnabled(true);
                userService.updateById(user);
            }
            return user;
        }
        SysUser owner = userService.getById(ownerId);
        if (owner != null) {
            return owner;
        }
        user.setMobileOwnerUserId(user.getId());
        user.setLoginEnabled(true);
        userService.updateById(user);
        return user;
    }

    private String generateUsername(Long tenantId, String mobile) {
        String base = mobile == null ? "user" : mobile.replace("+", "");
        String candidate = base;
        int suffix = 1;
        while (userService.count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, candidate)) > 0) {
            suffix += 1;
            candidate = base + "_" + suffix;
        }
        return candidate;
    }

    private String uniqueTenantCode(String requestedCode, String tenantName) {
        String base = sanitizeTenantCode(firstNonBlank(requestedCode, tenantName, "tenant"));
        String candidate = base;
        int suffix = 1;
        while (tenantService.count(new LambdaQueryWrapper<SysTenant>().eq(SysTenant::getCode, candidate)) > 0) {
            suffix += 1;
            candidate = base + "-" + suffix;
        }
        return candidate;
    }

    private String sanitizeTenantCode(String rawValue) {
        String normalized = safe(rawValue).trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (normalized.length() < 2) {
            normalized = "tenant-" + ThreadLocalRandom.current().nextInt(1000, 9999);
        }
        if (normalized.length() > 64) {
            normalized = normalized.substring(0, 64).replaceAll("-+$", "");
        }
        return normalized;
    }

    private String normalizeBizType(String bizType) {
        if (isBlank(bizType)) {
            return "COMMON";
        }
        String normalized = bizType.trim().toUpperCase(Locale.ROOT);
        return Set.of("COMMON", "LOGIN", "REGISTER", "INVITE", "MINIAPP").contains(normalized)
                ? normalized
                : "COMMON";
    }

    private String normalizeMobile(String mobile) {
        if (mobile == null) {
            return null;
        }
        String normalized = mobile.trim();
        if (!MOBILE_PATTERN.matcher(normalized).matches()) {
            return null;
        }
        return normalized;
    }

    private List<Long> parseRoleIds(String roleIds) {
        if (isBlank(roleIds)) {
            return new ArrayList<>();
        }
        return List.of(roleIds.split(",")).stream()
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(value -> {
                    try {
                        return Long.parseLong(value);
                    } catch (NumberFormatException ex) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private String joinRoleIds(List<Long> roleIds) {
        return roleIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }

    private Map<String, Object> tenantSelectResponse(List<TenantOption> options) {
        return ok(Map.of(
                "needTenantSelect", true,
                "tenantOptions", options.stream().map(TenantOption::toMap).toList()
        ));
    }

    private Map<String, Object> tenantSelectResponseByMaps(List<Map<String, Object>> options) {
        List<Map<String, Object>> normalized = (options == null ? List.<Map<String, Object>>of() : options).stream()
                .map(item -> Map.<String, Object>of(
                        "tenantId", asLong(item.get("tenantId")),
                        "tenantName", safe(String.valueOf(item.getOrDefault("tenantName", ""))),
                        "tenantCode", safe(String.valueOf(item.getOrDefault("tenantCode", ""))),
                        "source", safe(String.valueOf(item.getOrDefault("source", ""))),
                        "sourceLabel", safe(String.valueOf(item.getOrDefault("sourceLabel", "")))
                ))
                .toList();
        return ok(Map.of(
                "needTenantSelect", true,
                "tenantOptions", normalized
        ));
    }

    private TenantOption tenantOption(Long tenantId, String source, SysUser user, SysTenantInvite invite) {
        TenantSnapshot tenant = loadTenantSnapshot(tenantId);
        String sourceLabel = "INVITE".equals(source) ? "待加入企业" : "已有账号";
        return new TenantOption(
                tenantId,
                tenant == null ? tenantId : tenant.externalTenantId(),
                tenant == null ? "" : tenant.name(),
                tenant == null ? "" : tenant.code(),
                source,
                sourceLabel,
                user,
                invite
        );
    }

    private Map<String, Object> authSuccess(SysUser user, String message) {
        return authSuccess(user, user == null ? null : user.getTenantId(), message);
    }

    private Map<String, Object> authSuccess(SysUser user, Long tenantId, String message) {
        if (user == null) {
            return fail("账号不存在或已失效");
        }
        SysUser owner = ownerByUser(user);
        if (owner == null || !Boolean.TRUE.equals(owner.getEnabled()) || !Boolean.TRUE.equals(owner.getLoginEnabled())) {
            return fail("该账号已合并或停用，请使用主账号登录");
        }
        List<Map<String, Object>> tenantOptions = accessibleTenantOptionsByOwner(owner.getId());
        if (tenantOptions.isEmpty()) {
            return fail("当前账号未关联可访问租户");
        }
        Long defaultTenantId = asLong(tenantOptions.get(0).get("tenantId"));
        Long effectiveTenantId = tenantId == null ? defaultTenantId : tenantId;
        if (!containsTenantOption(tenantOptions, effectiveTenantId)) {
            return fail("所选企业不可登录");
        }
        ensureUserTenantBinding(owner.getId(), effectiveTenantId);
        String token = UUID.randomUUID().toString().replace("-", "");
        SysAuthToken authToken = new SysAuthToken();
        authToken.setTenantId(effectiveTenantId);
        authToken.setUserId(owner.getId());
        authToken.setMobileOwnerUserId(owner.getId());
        authToken.setMobile(safe(owner.getMobile()));
        authToken.setUsername(safe(owner.getUsername()));
        authToken.setToken(token);
        authToken.setExpireTime(LocalDateTime.now().plusDays(7));
        authToken.setLastAccessTime(LocalDateTime.now());
        authToken.setActive(true);
        authTokenService.save(authToken);

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("userId", owner.getId());
        data.put("mobileOwnerUserId", owner.getId());
        data.put("token", token);
        data.put("username", safe(owner.getUsername()));
        data.put("realName", safe(owner.getRealName()));
        data.put("tenantId", effectiveTenantId);
        data.put("mobile", safe(owner.getMobile()));
        data.put("tenantOptions", tenantOptions.stream()
                .map(item -> Map.<String, Object>of(
                        "tenantId", asLong(item.get("tenantId")),
                        "tenantInternalId", asLong(item.get("tenantInternalId")),
                        "tenantName", safe(String.valueOf(item.getOrDefault("tenantName", ""))),
                        "tenantCode", safe(String.valueOf(item.getOrDefault("tenantCode", ""))),
                        "source", safe(String.valueOf(item.getOrDefault("source", ""))),
                        "sourceLabel", safe(String.valueOf(item.getOrDefault("sourceLabel", "")))
                ))
                .toList());
        data.put("needTenantSelect", tenantId == null && tenantOptions.size() > 1);
        return Map.of("code", 200, "msg", message, "data", data);
    }

    private List<Map<String, Object>> accessibleTenantOptionsByOwner(Long ownerUserId) {
        if (ownerUserId == null) {
            return List.of();
        }
        String sql = """
                SELECT t.id AS internal_id,
                       t.tenant_id AS external_id,
                       t.name,
                       t.code
                FROM sys_user_tenant ut
                INNER JOIN sys_tenant t ON CAST(t.tenant_id AS UNSIGNED) = CAST(ut.tenant_id AS UNSIGNED)
                WHERE ut.user_id = ?
                  AND ut.enabled = 1
                  AND (ut.expire_time IS NULL OR ut.expire_time > NOW())
                  AND t.enabled = 1
                GROUP BY t.id, t.tenant_id, t.name, t.code
                ORDER BY t.tenant_id ASC
                """;
        return jdbcTemplate.query(sql, ps -> ps.setLong(1, ownerUserId), rs -> {
            List<Map<String, Object>> result = new ArrayList<>();
            while (rs.next()) {
                result.add(Map.<String, Object>of(
                        "tenantId", readLongOrNull(rs, "external_id"),
                        "tenantInternalId", readLong(rs, "internal_id"),
                        "tenantName", safe(rs.getString("name")),
                        "tenantCode", safe(rs.getString("code")),
                        "source", "USER",
                        "sourceLabel", "可访问租户"
                ));
            }
            return result;
        });
    }

    private TenantSnapshot loadTenantSnapshot(Long externalTenantId) {
        if (externalTenantId == null || externalTenantId <= 0) {
            return null;
        }
        String sql = """
                SELECT id, tenant_id, name, code
                FROM sys_tenant
                WHERE CAST(tenant_id AS UNSIGNED) = ?
                  AND enabled = 1
                LIMIT 1
                """;
        return jdbcTemplate.query(sql,
                ps -> ps.setLong(1, externalTenantId),
                rs -> {
                    if (!rs.next()) {
                        return null;
                    }
                    return new TenantSnapshot(
                            readLong(rs, "id"),
                            readLongOrNull(rs, "tenant_id"),
                            safe(rs.getString("name")),
                            safe(rs.getString("code"))
                    );
                });
    }

    private Long toInternalTenantId(Long externalTenantId) {
        if (externalTenantId == null || externalTenantId <= 0) {
            return null;
        }
        return tenantIdentityService.toInternalTenantId(externalTenantId);
    }

    private Long toExternalTenantId(Long internalTenantId) {
        if (internalTenantId == null || internalTenantId <= 0) {
            return 0L;
        }
        return tenantIdentityService.toExternalTenantId(internalTenantId);
    }

    private boolean containsTenantOption(List<Map<String, Object>> options, Long tenantId) {
        if (options == null || options.isEmpty() || tenantId == null) {
            return false;
        }
        return options.stream().map(item -> asLong(item.get("tenantId"))).anyMatch(tenantId::equals);
    }

    private Long asLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void ensureUserTenantBinding(Long userId, Long tenantId) {
        if (userId == null || tenantId == null) {
            return;
        }
        TenantContext.runWithoutTenant(() -> {
            SysUserTenant relation = userTenantService.getOne(new LambdaQueryWrapper<SysUserTenant>()
                    .eq(SysUserTenant::getUserId, userId)
                    .eq(SysUserTenant::getTenantId, tenantId)
                    .last("limit 1"));
            if (relation == null) {
                relation = new SysUserTenant();
                relation.setUserId(userId);
                relation.setTenantId(tenantId);
                relation.setEnabled(true);
                relation.setRelationType("PERMANENT");
                relation.setExpireTime(null);
                userTenantService.save(relation);
                return;
            }
            if (!Boolean.TRUE.equals(relation.getEnabled()) || (relation.getExpireTime() != null && !relation.getExpireTime().isAfter(LocalDateTime.now()))) {
                relation.setEnabled(true);
                relation.setExpireTime(null);
                if (isBlank(relation.getRelationType())) {
                    relation.setRelationType("PERMANENT");
                }
                userTenantService.updateById(relation);
            }
        });
    }

    private Map<String, Object> ok(Map<String, Object> data) {
        return Map.of("code", 200, "msg", "ok", "data", data);
    }

    private Map<String, Object> fail(String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of());
    }

    private Map<String, Object> failWithCode(String errorCode, String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of("errorCode", safe(errorCode)));
    }

    private boolean isSuccess(Map<String, Object> payload) {
        if (payload == null) {
            return false;
        }
        Object code = payload.get("code");
        if (code instanceof Number number) {
            return number.intValue() == 200;
        }
        return "200".equals(String.valueOf(code));
    }

    private String randomSmsCode() {
        return String.valueOf(ThreadLocalRandom.current().nextInt(100000, 1000000));
    }

    private String randomInviteCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String defaultRealName(String mobile) {
        String tail = mobile == null || mobile.length() < 4 ? safe(mobile) : mobile.substring(mobile.length() - 4);
        return "手机用户" + tail;
    }

    private String displayName(SysUser user) {
        return firstNonBlank(user.getRealName(), user.getUsername(), "系统");
    }

    private String blankToDefault(String value, String defaultValue) {
        return isBlank(value) ? defaultValue : value.trim();
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (!isBlank(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private record TenantOption(
            Long tenantId,
            Long externalTenantId,
            String tenantName,
            String tenantCode,
            String source,
            String sourceLabel,
            SysUser user,
            SysTenantInvite invite
    ) {
        private Map<String, Object> toMap() {
            return Map.of(
                    "tenantId", externalTenantId == null ? 0L : externalTenantId,
                    "tenantInternalId", tenantId == null ? 0L : tenantId,
                    "tenantName", tenantName == null ? "" : tenantName,
                    "tenantCode", tenantCode == null ? "" : tenantCode,
                    "source", source == null ? "" : source,
                    "sourceLabel", sourceLabel == null ? "" : sourceLabel
            );
        }
    }

    private record TenantSnapshot(
            Long internalTenantId,
            Long externalTenantId,
            String name,
            String code
    ) {
    }
}
