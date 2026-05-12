package com.yanran.oa.modules.system.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yanran.oa.common.security.AccessControlContext;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.common.tenant.UserContext;
import com.yanran.oa.modules.system.entity.SysDept;
import com.yanran.oa.modules.system.entity.SysMenu;
import com.yanran.oa.modules.system.entity.SysRole;
import com.yanran.oa.modules.system.entity.SysRoleDept;
import com.yanran.oa.modules.system.entity.SysRoleFieldPermission;
import com.yanran.oa.modules.system.entity.SysRoleMenu;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.entity.SysTenantMenuPermission;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.entity.SysUserRole;
import com.yanran.oa.modules.system.entity.SysUserTenant;
import com.yanran.oa.modules.system.service.SysDeptService;
import com.yanran.oa.modules.system.service.SysMenuService;
import com.yanran.oa.modules.system.service.SysRoleDeptService;
import com.yanran.oa.modules.system.service.SysRoleFieldPermissionService;
import com.yanran.oa.modules.system.service.SysRoleMenuService;
import com.yanran.oa.modules.system.service.SysRoleService;
import com.yanran.oa.modules.system.service.SysTenantService;
import com.yanran.oa.modules.system.service.SysTenantMenuPermissionService;
import com.yanran.oa.modules.system.service.SysUserRoleService;
import com.yanran.oa.modules.system.service.SysUserService;
import com.yanran.oa.modules.system.service.SysUserTenantService;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

@Service
public class AccessControlService {
    public static final Long DEFAULT_PLATFORM_TENANT_ID = 156203L;
    public static final String ACCESS_LEVEL_PLATFORM_ADMIN = "PLATFORM_ADMIN";
    public static final String ACCESS_LEVEL_TENANT_ADMIN = "TENANT_ADMIN";
    public static final String ACCESS_LEVEL_TENANT_USER = "TENANT_USER";
    public static final String ROLE_CODE_SUPER_ADMIN = "SUPER_ADMIN";
    public static final String ROLE_CODE_TENANT_ADMIN = "TENANT_ADMIN";
    public static final Set<String> SEPARATION_ROLE_CODES = Set.of("SECURITY_ADMIN", "SYSTEM_ADMIN", "AUDIT_ADMIN");
    private static final List<Map<String, Object>> DATA_SCOPE_OPTIONS = List.of(
            scopeOption("TENANT", "本租户数据", "可查看当前租户全部数据", false, 5),
            scopeOption("CUSTOM", "自定义部门", "按配置部门并继承下级部门", true, 4),
            scopeOption("DEPT_AND_CHILD", "本部门及下级", "可查看本部门及下级部门数据", false, 3),
            scopeOption("DEPT", "本部门数据", "仅可查看本部门数据", false, 2),
            scopeOption("SELF", "仅本人数据", "仅可查看本人负责或本人相关数据", false, 1),
            scopeOption("ALL", "平台全部数据", "仅平台超级管理员使用", false, 6)
    );

    private final SysUserService userService;
    private final SysUserRoleService userRoleService;
    private final SysUserTenantService userTenantService;
    private final SysRoleService roleService;
    private final SysRoleDeptService roleDeptService;
    private final SysRoleFieldPermissionService roleFieldPermissionService;
    private final SysRoleMenuService roleMenuService;
    private final SysMenuService menuService;
    private final SysTenantService tenantService;
    private final SysTenantMenuPermissionService tenantMenuPermissionService;
    private final SysDeptService deptService;
    private final FieldPermissionMetadataService fieldPermissionMetadataService;
    private final TenantSubscriptionService tenantSubscriptionService;

    public AccessControlService(
            SysUserService userService,
            SysUserRoleService userRoleService,
            SysUserTenantService userTenantService,
            SysRoleService roleService,
            SysRoleDeptService roleDeptService,
            SysRoleFieldPermissionService roleFieldPermissionService,
            SysRoleMenuService roleMenuService,
            SysMenuService menuService,
            SysTenantService tenantService,
            SysTenantMenuPermissionService tenantMenuPermissionService,
            SysDeptService deptService,
            FieldPermissionMetadataService fieldPermissionMetadataService,
            TenantSubscriptionService tenantSubscriptionService
    ) {
        this.userService = userService;
        this.userRoleService = userRoleService;
        this.userTenantService = userTenantService;
        this.roleService = roleService;
        this.roleDeptService = roleDeptService;
        this.roleFieldPermissionService = roleFieldPermissionService;
        this.roleMenuService = roleMenuService;
        this.menuService = menuService;
        this.tenantService = tenantService;
        this.tenantMenuPermissionService = tenantMenuPermissionService;
        this.deptService = deptService;
        this.fieldPermissionMetadataService = fieldPermissionMetadataService;
        this.tenantSubscriptionService = tenantSubscriptionService;
    }

    public Optional<SysUser> currentUser() {
        Long userId = UserContext.getUserId();
        String username = UserContext.getUsername();
        if (userId == null && (username == null || username.isBlank())) {
            return Optional.empty();
        }
        return TenantContext.callWithoutTenant(() -> Optional.ofNullable(userService.getOne(
                new LambdaQueryWrapper<SysUser>()
                        .eq(userId != null, SysUser::getId, userId)
                        .eq(userId == null && username != null && !username.isBlank(), SysUser::getUsername, username == null ? null : username.trim())
                        .last("limit 1")
        )));
    }

    public List<SysRole> currentRoles() {
        Optional<SysUser> currentUser = currentUser();
        if (currentUser.isEmpty()) {
            return List.of();
        }
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            tenantId = currentUser.get().getTenantId();
        }
        return rolesOfUser(currentUser.get().getId(), tenantId);
    }

    public Set<Long> currentRoleIds() {
        return currentRoles().stream()
                .map(SysRole::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public Set<String> currentRoleCodes() {
        return currentRoles().stream()
                .map(SysRole::getCode)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(code -> !code.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public String currentAccessLevel() {
        return resolveAccessLevel(currentRoles());
    }

    public boolean isPlatformAdmin() {
        return ACCESS_LEVEL_PLATFORM_ADMIN.equals(currentAccessLevel());
    }

    public boolean isTenantAdmin() {
        return ACCESS_LEVEL_TENANT_ADMIN.equals(currentAccessLevel());
    }

    public boolean isTenantUser() {
        return ACCESS_LEVEL_TENANT_USER.equals(currentAccessLevel());
    }

    public boolean canManageAllTenants() {
        return canManageAllTenants(currentUser(), currentRoles());
    }

    public boolean canManageTenant(Long tenantId) {
        if (tenantId == null) {
            return false;
        }
        return accessibleTenants().stream()
                .map(SysTenant::getTenantId)
                .filter(Objects::nonNull)
                .anyMatch(tenantId::equals);
    }

    public List<SysTenant> operableTenantsForCurrentContext() {
        Optional<SysUser> currentUser = currentUser();
        if (currentUser.isEmpty()) {
            return List.of();
        }
        Long contextTenantId = TenantContext.getTenantId();
        Long effectiveTenantId = contextTenantId != null ? contextTenantId : currentUser.get().getTenantId();
        if (isPlatformAdmin() && isPlatformTenant(effectiveTenantId)) {
            return accessibleTenants();
        }
        return accessibleTenants().stream()
                .filter(tenant -> Objects.equals(tenant.getTenantId(), effectiveTenantId))
                .toList();
    }

    public boolean canOperateTenantFromCurrentContext(Long tenantId) {
        if (tenantId == null) {
            return false;
        }
        return operableTenantsForCurrentContext().stream()
                .map(SysTenant::getTenantId)
                .filter(Objects::nonNull)
                .anyMatch(tenantId::equals);
    }

    public Optional<SysTenant> tenantSetting(Long tenantId) {
        if (tenantId == null) {
            return Optional.empty();
        }
        return TenantContext.callWithoutTenant(() -> Optional.ofNullable(tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getTenantId, tenantId)
                .last("limit 1"))));
    }

    public Map<String, Object> tenantPackageInfo(Long tenantId) {
        SysTenant tenant = tenantSetting(tenantId).orElse(null);
        if (tenant == null) {
            return Map.of();
        }
        return tenantSubscriptionService.subscriptionSnapshot(tenantId);
    }

    public Map<String, Object> tenantSecurityProfile(Long tenantId) {
        SysTenant tenant = tenantSetting(tenantId).orElse(null);
        if (tenant == null) {
            return Map.of();
        }
        return Map.of(
                "approvalCenterEnabled", Boolean.TRUE.equals(tenant.getApprovalCenterEnabled()),
                "projectEnabled", Boolean.TRUE.equals(tenant.getProjectEnabled()),
                "operationAuditEnabled", Boolean.TRUE.equals(tenant.getOperationAuditEnabled()),
                "threeMemberSeparationEnabled", Boolean.TRUE.equals(tenant.getThreeMemberSeparationEnabled()),
                "privilegeGuardEnabled", Boolean.TRUE.equals(tenant.getPrivilegeGuardEnabled()),
                "cryptoMode", safe(tenant.getCryptoMode())
        );
    }

    public boolean isFeatureEnabled(Long tenantId, String featureCode) {
        SysTenant tenant = tenantSetting(tenantId).orElse(null);
        if (tenant == null) {
            return false;
        }
        if (tenantSubscriptionService.tenantExpired(tenantId)
                && !Set.of(
                FeatureCodeCatalog.FEATURE_OPERATION_AUDIT,
                FeatureCodeCatalog.FEATURE_PRIVILEGE_GUARD,
                FeatureCodeCatalog.FEATURE_THREE_MEMBER_SEPARATION
        ).contains(normalizeFeatureCode(featureCode))) {
            return false;
        }
        if (!tenantSubscriptionService.packageFeatureEnabled(tenantId, normalizeFeatureCode(featureCode))) {
            return false;
        }
        String normalized = featureCode == null ? "" : featureCode.trim().toUpperCase();
        return switch (normalized) {
            case "APPROVAL_CENTER" -> Boolean.TRUE.equals(tenant.getApprovalCenterEnabled());
            case "PROJECT" -> Boolean.TRUE.equals(tenant.getProjectEnabled());
            case "FORM_ENGINE", "WORKFLOW_ENGINE", "PACKAGE_CENTER", "BILLING" -> true;
            case "OPERATION_AUDIT" -> Boolean.TRUE.equals(tenant.getOperationAuditEnabled());
            case "PRIVILEGE_GUARD" -> Boolean.TRUE.equals(tenant.getPrivilegeGuardEnabled());
            case "THREE_MEMBER_SEPARATION" -> Boolean.TRUE.equals(tenant.getThreeMemberSeparationEnabled());
            default -> true;
        };
    }

    public String featureDisabledMessage(Long tenantId, String featureCode, String featureName) {
        if (isFeatureEnabled(tenantId, featureCode)) {
            return null;
        }
        SysTenant tenant = tenantSetting(tenantId).orElse(null);
        String packageName = tenant == null ? "当前套餐" : safe(tenant.getPackageName());
        if (tenantSubscriptionService.tenantExpired(tenantId)) {
            return packageName + "已到期，请续费后继续使用" + (featureName == null ? "该能力" : featureName);
        }
        return packageName + "未开通" + (featureName == null ? "该能力" : featureName);
    }

    public String quotaExceededMessage(Long tenantId, String quotaCode, long nextCount) {
        SysTenant tenant = tenantSetting(tenantId).orElse(null);
        if (tenant == null) {
            return "租户不存在";
        }
        int limit = quotaLimit(tenant, quotaCode);
        if (limit <= 0 || nextCount <= limit) {
            return null;
        }
        String label = switch (quotaCode == null ? "" : quotaCode.trim().toUpperCase()) {
            case "USER" -> "用户";
            case "ROLE" -> "角色";
            case "FORM" -> "表单";
            case "PROCESS" -> "流程";
            case "PROJECT" -> "项目";
            default -> "资源";
        };
        return safe(tenant.getPackageName()) + "最多支持 " + limit + " 个" + label + "，请升级套餐";
    }

    public String validateRoleAccessLevel(Long tenantId, String accessLevel) {
        String normalized = normalizeAccessLevel(accessLevel);
        if (normalized == null) {
            return "角色权限层级无效";
        }
        boolean platformTenant = isPlatformTenant(tenantId);
        if (!platformTenant && ACCESS_LEVEL_PLATFORM_ADMIN.equals(normalized)) {
            return "非默认租户下不可配置平台管理员";
        }
        if (isPlatformAdmin()) {
            return null;
        }
        if (isTenantAdmin() && (ACCESS_LEVEL_TENANT_ADMIN.equals(normalized) || ACCESS_LEVEL_TENANT_USER.equals(normalized))) {
            return null;
        }
        return "当前账号无权配置该角色层级";
    }

    public String validateRoleAssignment(Long tenantId, Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return "请至少分配一个角色";
        }
        List<SysRole> roles = TenantContext.callWithoutTenant(() -> roleService.listByIds(roleIds.stream().filter(Objects::nonNull).distinct().toList()));
        if (roles.size() != roleIds.stream().filter(Objects::nonNull).distinct().count()) {
            return "角色分配包含无效角色";
        }
        if (roles.stream().anyMatch(role -> !Objects.equals(role.getTenantId(), tenantId))) {
            return "角色分配包含跨租户角色";
        }
        if (Boolean.TRUE.equals(tenantSetting(tenantId).map(SysTenant::getPrivilegeGuardEnabled).orElse(Boolean.TRUE))) {
            boolean platformTenant = isPlatformTenant(tenantId);
            if (roles.stream().anyMatch(role -> ACCESS_LEVEL_PLATFORM_ADMIN.equals(normalizeAccessLevel(role.getAccessLevel())))) {
                if (!platformTenant) {
                    return "非默认租户下不可分配平台管理员角色";
                }
                if (!isPlatformAdmin()) {
                    return "当前账号无权分配平台管理员角色";
                }
            }
            if (!isPlatformAdmin()
                    && roles.stream().anyMatch(role -> !Set.of(ACCESS_LEVEL_TENANT_ADMIN, ACCESS_LEVEL_TENANT_USER)
                            .contains(normalizeAccessLevel(role.getAccessLevel())))) {
                return "当前账号无权分配该角色层级";
            }
        }
        if (Boolean.TRUE.equals(tenantSetting(tenantId).map(SysTenant::getThreeMemberSeparationEnabled).orElse(Boolean.TRUE))) {
            long separationRoleCount = roles.stream()
                    .map(SysRole::getCode)
                    .filter(Objects::nonNull)
                    .map(String::trim)
                    .filter(SEPARATION_ROLE_CODES::contains)
                    .count();
            if (separationRoleCount > 1) {
                return "安全管理员、系统管理员、审计管理员不能由同一账号兼任";
            }
        }
        return null;
    }

    public List<SysTenant> accessibleTenants() {
        Optional<SysUser> currentUser = currentUser();
        if (currentUser.isEmpty()) {
            return List.of();
        }
        ensurePrimaryTenantBinding(currentUser.get().getId(), currentUser.get().getTenantId());
        List<Long> tenantIds = TenantContext.callWithoutTenant(() -> userTenantService.list(new LambdaQueryWrapper<SysUserTenant>()
                        .eq(SysUserTenant::getUserId, currentUser.get().getId())
                        .eq(SysUserTenant::getEnabled, true)
                        .orderByAsc(SysUserTenant::getTenantId)))
                .stream()
                .filter(item -> item.getExpireTime() == null || item.getExpireTime().isAfter(LocalDateTime.now()))
                .map(SysUserTenant::getTenantId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (tenantIds.isEmpty()) {
            return List.of();
        }
        return tenantService.list(new LambdaQueryWrapper<SysTenant>()
                .in(SysTenant::getTenantId, tenantIds)
                .orderByAsc(SysTenant::getId));
    }

    public Set<String> currentMenuPaths() {
        List<SysRole> roles = currentRoles();
        if (roles.isEmpty()) {
            return Set.of();
        }
        List<Long> roleIds = roles.stream().map(SysRole::getId).distinct().toList();
        Long tenantId = TenantContext.getTenantId();
        return TenantContext.callWithoutTenant(() -> {
            Set<Long> menuIds = scopedMenuIdsByRoleIds(roleIds, tenantId);
            if (menuIds.isEmpty()) {
                return Set.<String>of();
            }
            return menuService.listByIds(menuIds).stream()
                    .filter(menu -> Boolean.TRUE.equals(menu.getEnabled()))
                    .map(SysMenu::getPath)
                    .filter(path -> path != null && !path.isBlank())
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        });
    }

    public Set<Long> currentSidebarMenuIds() {
        List<SysRole> roles = currentRoles();
        if (roles.isEmpty()) {
            return Set.of();
        }
        List<Long> roleIds = roles.stream().map(SysRole::getId).distinct().toList();
        Long tenantId = TenantContext.getTenantId();
        return TenantContext.callWithoutTenant(() -> {
            Set<Long> scopedMenuIds = scopedMenuIdsByRoleIds(roleIds, tenantId);
            if (scopedMenuIds.isEmpty()) {
                return Set.<Long>of();
            }
            List<SysMenu> platformMenus = menuService.list(new LambdaQueryWrapper<SysMenu>()
                    .eq(SysMenu::getTenantId, DEFAULT_PLATFORM_TENANT_ID)
                    .eq(SysMenu::getEnabled, true)
                    .orderByAsc(SysMenu::getSort)
                    .orderByAsc(SysMenu::getId));
            Map<Long, SysMenu> menuMap = platformMenus.stream()
                    .collect(Collectors.toMap(SysMenu::getId, menu -> menu, (left, right) -> left, LinkedHashMap::new));
            LinkedHashSet<Long> result = new LinkedHashSet<>();
            platformMenus.stream()
                    .filter(menu -> scopedMenuIds.contains(menu.getId()))
                    .filter(menu -> Integer.valueOf(1).equals(Optional.ofNullable(menu.getType()).orElse(1)))
                    .forEach(menu -> {
                        Long currentId = menu.getId();
                        while (currentId != null && currentId > 0 && result.add(currentId)) {
                            SysMenu current = menuMap.get(currentId);
                            currentId = current == null ? null : current.getParentId();
                        }
                    });
            return result;
        });
    }

    public Set<String> currentPermissions() {
        List<SysRole> roles = currentRoles();
        if (roles.isEmpty()) {
            return Set.of();
        }
        List<Long> roleIds = roles.stream().map(SysRole::getId).distinct().toList();
        Long tenantId = TenantContext.getTenantId();
        return TenantContext.callWithoutTenant(() -> {
            Set<Long> menuIds = scopedMenuIdsByRoleIds(roleIds, tenantId);
            if (menuIds.isEmpty()) {
                return Set.<String>of();
            }
            return menuService.listByIds(menuIds).stream()
                    .map(SysMenu::getPerms)
                    .filter(perms -> perms != null && !perms.isBlank())
                    .flatMap(perms -> List.of(perms.split(",")).stream())
                    .map(String::trim)
                    .filter(perms -> !perms.isBlank())
                    .collect(Collectors.toCollection(LinkedHashSet::new));
        });
    }

    public boolean hasPermission(String permission) {
        if (permission == null || permission.isBlank()) {
            return true;
        }
        return bypassPermissionGuard() || currentPermissions().contains(permission.trim());
    }

    public boolean hasAnyPermission(Collection<String> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return true;
        }
        if (bypassPermissionGuard()) {
            return true;
        }
        Set<String> currentPermissions = currentPermissions();
        return permissions.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(permission -> !permission.isBlank())
                .anyMatch(currentPermissions::contains);
    }

    public boolean hasAllPermissions(Collection<String> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return true;
        }
        if (bypassPermissionGuard()) {
            return true;
        }
        Set<String> currentPermissions = currentPermissions();
        return permissions.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(permission -> !permission.isBlank())
                .allMatch(currentPermissions::contains);
    }

    public List<Map<String, Object>> supportedDataScopes() {
        if (canManageAllTenants()) {
            return DATA_SCOPE_OPTIONS;
        }
        return DATA_SCOPE_OPTIONS.stream()
                .filter(item -> !"ALL".equals(item.get("code")))
                .toList();
    }

    public AccessProfile currentAccessProfile() {
        AccessProfile profile = AccessControlContext.getProfile();
        if (profile != null) {
            return profile;
        }
        Optional<SysUser> currentUser = currentUser();
        Long tenantId = currentUser.map(SysUser::getTenantId).orElse(DEFAULT_PLATFORM_TENANT_ID);
        return resolveAccessProfile(tenantId);
    }

    public AccessProfile resolveAccessProfile(Long tenantId) {
        AccessProfile cached = AccessControlContext.getProfile();
        if (cached != null && Objects.equals(cached.tenantId(), tenantId)) {
            return cached;
        }

        Optional<SysUser> currentUser = currentUser();
        List<SysRole> roles = currentUser.map(user -> rolesOfUser(user.getId(), tenantId)).orElseGet(List::of);
        DataScope dataScope = resolveDataScope(tenantId, currentUser, roles);
        Map<String, Map<String, FieldAccess>> fieldPermissions = resolveFieldPermissions(roles);
        return new AccessProfile(tenantId, dataScope, fieldPermissions);
    }

    public DataScope resolveDataScope(Long tenantId) {
        return resolveAccessProfile(tenantId).dataScope();
    }

    public Map<String, Map<String, FieldAccess>> currentFieldPermissions() {
        return currentAccessProfile().fieldPermissions();
    }

    public Map<String, FieldAccess> currentFieldPermissions(String moduleCode) {
        return currentFieldPermissions().getOrDefault(moduleCode, Map.of());
    }

    public Map<String, FieldAccess> currentFieldPermissions(List<String> moduleCodes) {
        LinkedHashMap<String, FieldAccess> result = new LinkedHashMap<>();
        for (String moduleCode : moduleCodes) {
            result.putAll(currentFieldPermissions(moduleCode));
        }
        return result;
    }

    private DataScope resolveDataScope(Long tenantId, Optional<SysUser> currentUser, List<SysRole> roles) {
        if (currentUser.isEmpty()) {
            return DataScope.fullTenant(tenantId);
        }
        SysUser user = currentUser.get();
        if (canManageAllTenants(currentUser, roles)) {
            return DataScope.fullTenant(tenantId, user, "ALL", 6);
        }
        if (!hasTenantRelation(user.getId(), tenantId)) {
            return DataScope.forbidden(tenantId, user);
        }
        if (roles.isEmpty()) {
            return DataScope.selfOnly(tenantId, user, 1);
        }

        if (roles.stream().anyMatch(role -> "ALL".equalsIgnoreCase(role.getDataScope()) || "TENANT".equalsIgnoreCase(role.getDataScope()))) {
            return DataScope.fullTenant(tenantId, user, "TENANT", 5);
        }

        LinkedHashSet<Long> visibleDeptIds = new LinkedHashSet<>();
        int scopePriority = 1;
        String scopeCode = "SELF";
        if (roles.stream().anyMatch(role -> "DEPT_AND_CHILD".equalsIgnoreCase(role.getDataScope())) && user.getDeptId() != null) {
            visibleDeptIds.addAll(expandDeptIds(tenantId, List.of(user.getDeptId())));
            scopePriority = 3;
            scopeCode = "DEPT_AND_CHILD";
        }
        if (roles.stream().anyMatch(role -> "DEPT".equalsIgnoreCase(role.getDataScope())) && user.getDeptId() != null) {
            visibleDeptIds.add(user.getDeptId());
            scopePriority = Math.max(scopePriority, 2);
            if ("SELF".equals(scopeCode)) {
                scopeCode = "DEPT";
            }
        }
        List<Long> customRoleIds = roles.stream()
                .filter(role -> "CUSTOM".equalsIgnoreCase(role.getDataScope()))
                .map(SysRole::getId)
                .toList();
        if (!customRoleIds.isEmpty()) {
            List<Long> customDeptIds = roleDeptService.list(new LambdaQueryWrapper<SysRoleDept>()
                            .in(SysRoleDept::getRoleId, customRoleIds))
                    .stream()
                    .map(SysRoleDept::getDeptId)
                    .distinct()
                    .toList();
            visibleDeptIds.addAll(expandDeptIds(tenantId, customDeptIds));
            scopePriority = Math.max(scopePriority, 4);
            scopeCode = "CUSTOM";
        }
        if (!visibleDeptIds.isEmpty()) {
            return DataScope.deptScoped(tenantId, user, visibleDeptIds, scopeCode, scopePriority);
        }
        return DataScope.selfOnly(tenantId, user, scopePriority);
    }

    private Map<String, Map<String, FieldAccess>> resolveFieldPermissions(List<SysRole> roles) {
        LinkedHashMap<String, Map<String, FieldAccess>> result = new LinkedHashMap<>();
        Map<Long, Map<String, FieldAccess>> roleFieldMap = roleFieldPermissionsByRole(roles.stream().map(SysRole::getId).toList());
        for (FieldPermissionMetadataService.ModuleMeta module : fieldPermissionMetadataService.modules()) {
            LinkedHashMap<String, FieldAccess> fields = new LinkedHashMap<>();
            for (FieldPermissionMetadataService.FieldMeta field : module.fields()) {
                FieldAccess defaultAccess = new FieldAccess(field.defaultVisible(), field.defaultEditable());
                boolean visible = roles.isEmpty();
                boolean editable = roles.isEmpty();
                if (!roles.isEmpty()) {
                    for (SysRole role : roles) {
                        FieldAccess roleAccess = roleFieldMap.getOrDefault(role.getId(), Map.of())
                                .getOrDefault(permissionKey(module.moduleCode(), field.fieldKey()), defaultAccess);
                        visible = visible || roleAccess.visible();
                        editable = editable || roleAccess.editable();
                    }
                } else {
                    visible = defaultAccess.visible();
                    editable = defaultAccess.editable();
                }
                if (!visible) {
                    editable = false;
                }
                fields.put(field.fieldKey(), new FieldAccess(visible, editable));
            }
            result.put(module.moduleCode(), Map.copyOf(fields));
        }
        return Map.copyOf(result);
    }

    private Map<Long, Map<String, FieldAccess>> roleFieldPermissionsByRole(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return Map.of();
        }
        return TenantContext.callWithoutTenant(() -> roleFieldPermissionService.list(new LambdaQueryWrapper<SysRoleFieldPermission>()
                        .in(SysRoleFieldPermission::getRoleId, roleIds))
                .stream()
                .collect(Collectors.groupingBy(SysRoleFieldPermission::getRoleId,
                        LinkedHashMap::new,
                        Collectors.toMap(
                                item -> permissionKey(item.getModuleCode(), item.getFieldKey()),
                                item -> new FieldAccess(Boolean.TRUE.equals(item.getVisible()), Boolean.TRUE.equals(item.getEditable())),
                                (left, right) -> right,
                                LinkedHashMap::new
                        ))));
    }

    public Set<Long> expandDeptIds(Long tenantId, Collection<Long> rootDeptIds) {
        if (rootDeptIds == null || rootDeptIds.isEmpty()) {
            return Set.of();
        }
        List<SysDept> allDepts = deptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId));
        Map<Long, List<Long>> childrenMap = allDepts.stream()
                .collect(Collectors.groupingBy(
                        dept -> Optional.ofNullable(dept.getParentId()).orElse(0L),
                        Collectors.mapping(SysDept::getId, Collectors.toList())
                ));

        LinkedHashSet<Long> result = new LinkedHashSet<>();
        ArrayDeque<Long> queue = new ArrayDeque<>(rootDeptIds.stream().filter(Objects::nonNull).toList());
        while (!queue.isEmpty()) {
            Long currentId = queue.poll();
            if (!result.add(currentId)) {
                continue;
            }
            for (Long childId : childrenMap.getOrDefault(currentId, List.of())) {
                queue.offer(childId);
            }
        }
        return result;
    }

    public Set<Long> deptIdsWithAncestors(Long tenantId, Collection<Long> visibleDeptIds) {
        if (visibleDeptIds == null || visibleDeptIds.isEmpty()) {
            return Set.of();
        }
        List<SysDept> allDepts = deptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId));
        Map<Long, SysDept> deptMap = allDepts.stream().collect(Collectors.toMap(SysDept::getId, dept -> dept));
        LinkedHashSet<Long> result = new LinkedHashSet<>();
        for (Long deptId : visibleDeptIds) {
            Long currentId = deptId;
            while (currentId != null && currentId > 0 && result.add(currentId)) {
                SysDept current = deptMap.get(currentId);
                currentId = current == null ? null : current.getParentId();
            }
        }
        return result;
    }

    public List<SysRole> rolesOfUser(Long userId) {
        Long tenantId = TenantContext.getTenantId();
        return rolesOfUser(userId, tenantId);
    }

    public List<SysRole> rolesOfUser(Long userId, Long tenantId) {
        if (userId == null) {
            return List.of();
        }
        return TenantContext.callWithoutTenant(() -> {
            List<Long> roleIds = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                            .eq(SysUserRole::getUserId, userId)
                            .eq(tenantId != null, SysUserRole::getTenantId, tenantId))
                    .stream()
                    .map(SysUserRole::getRoleId)
                    .distinct()
                    .toList();
            if (roleIds.isEmpty()) {
                return List.<SysRole>of();
            }
            return roleService.listByIds(roleIds).stream()
                    .filter(role -> tenantId == null || Objects.equals(role.getTenantId(), tenantId))
                    .filter(role -> Boolean.TRUE.equals(role.getEnabled()))
                    .sorted(Comparator.comparing(SysRole::getId))
                    .toList();
        });
    }

    public Map<Long, Set<String>> menuPathMapByUserIds(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        return TenantContext.callWithoutTenant(() -> {
            List<SysUserRole> userRoles = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                    .in(SysUserRole::getUserId, userIds));
            Map<Long, List<Long>> roleIdsByUser = userRoles.stream()
                    .collect(Collectors.groupingBy(SysUserRole::getUserId, Collectors.mapping(SysUserRole::getRoleId, Collectors.toList())));
            Set<Long> roleIds = userRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
            if (roleIds.isEmpty()) {
                return Map.<Long, Set<String>>of();
            }
            Map<Long, Set<Long>> menuIdsByRole = roleMenuService.list(new LambdaQueryWrapper<SysRoleMenu>()
                            .in(SysRoleMenu::getRoleId, roleIds))
                    .stream()
                    .collect(Collectors.groupingBy(SysRoleMenu::getRoleId, Collectors.mapping(SysRoleMenu::getMenuId, Collectors.toSet())));
            Set<Long> menuIds = menuIdsByRole.values().stream().flatMap(Set::stream).collect(Collectors.toSet());
            Map<Long, String> pathMap = menuIds.isEmpty() ? Map.of() : menuService.listByIds(menuIds).stream()
                    .filter(menu -> menu.getPath() != null && !menu.getPath().isBlank())
                    .collect(Collectors.toMap(SysMenu::getId, SysMenu::getPath));

            Map<Long, Set<String>> result = new LinkedHashMap<>();
            for (Long userId : userIds) {
                Long tenantId = currentUserTenantId(userId);
                Set<Long> tenantAllowedMenuIds = tenantEnabledMenuIds(tenantId);
                Set<String> paths = roleIdsByUser.getOrDefault(userId, List.of()).stream()
                        .map(menuIdsByRole::get)
                        .filter(Objects::nonNull)
                        .flatMap(Set::stream)
                        .filter(menuId -> tenantAllowedMenuIds.isEmpty() || tenantAllowedMenuIds.contains(menuId))
                        .map(pathMap::get)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toCollection(LinkedHashSet::new));
                result.put(userId, paths);
            }
            return result;
        });
    }

    public Set<Long> tenantEnabledMenuIds(Long tenantId) {
        if (tenantId == null || tenantId <= 0) {
            return allPlatformMenuIds();
        }
        SysTenant tenant = tenantSetting(tenantId).orElse(null);
        if (tenant == null || !Boolean.TRUE.equals(tenant.getMenuPermissionConfigured())) {
            return allPlatformMenuIds();
        }
        return tenantMenuPermissionService.list(new LambdaQueryWrapper<SysTenantMenuPermission>()
                        .eq(SysTenantMenuPermission::getTenantId, tenantId))
                .stream()
                .map(SysTenantMenuPermission::getMenuId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<Long> allPlatformMenuIds() {
        return menuService.list(new LambdaQueryWrapper<SysMenu>()
                        .eq(SysMenu::getTenantId, DEFAULT_PLATFORM_TENANT_ID)
                        .eq(SysMenu::getEnabled, true)
                        .orderByAsc(SysMenu::getSort)
                        .orderByAsc(SysMenu::getId))
                .stream()
                .map(SysMenu::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<Long> scopedMenuIdsByRoleIds(List<Long> roleIds, Long tenantId) {
        Set<Long> roleMenuIds = roleMenuService.list(new LambdaQueryWrapper<SysRoleMenu>()
                        .in(SysRoleMenu::getRoleId, roleIds))
                .stream()
                .map(SysRoleMenu::getMenuId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (roleMenuIds.isEmpty()) {
            return Set.of();
        }
        Set<Long> tenantMenuIds = tenantEnabledMenuIds(tenantId);
        return roleMenuIds.stream()
                .filter(menuId -> tenantMenuIds.isEmpty() || tenantMenuIds.contains(menuId))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private boolean bypassPermissionGuard() {
        if (!canManageAllTenants()) {
            return false;
        }
        Optional<SysUser> currentUser = currentUser();
        Long currentTenantId = TenantContext.getTenantId();
        return currentUser
                .map(SysUser::getTenantId)
                .map(userTenantId -> currentTenantId == null || Objects.equals(userTenantId, currentTenantId))
                .orElse(true);
    }

    private Long currentUserTenantId(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = userService.getById(userId);
        return user == null ? null : user.getTenantId();
    }

    private boolean hasTenantRelation(Long userId, Long tenantId) {
        if (userId == null || tenantId == null) {
            return false;
        }
        return TenantContext.callWithoutTenant(() -> userTenantService.count(new LambdaQueryWrapper<SysUserTenant>()
                .eq(SysUserTenant::getUserId, userId)
                .eq(SysUserTenant::getTenantId, tenantId)
                .eq(SysUserTenant::getEnabled, true)
                .and(w -> w.isNull(SysUserTenant::getExpireTime).or().gt(SysUserTenant::getExpireTime, LocalDateTime.now()))) > 0);
    }

    private void ensurePrimaryTenantBinding(Long userId, Long tenantId) {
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
                if (relation.getRelationType() == null || relation.getRelationType().isBlank()) {
                    relation.setRelationType("PERMANENT");
                }
                userTenantService.updateById(relation);
            }
        });
    }

    public Set<Long> visibleUserIds(Long tenantId) {
        DataScope dataScope = resolveDataScope(tenantId);
        if (!dataScope.tenantAllowed()) {
            return Set.of();
        }
        return userService.list(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getTenantId, tenantId)
                        .orderByAsc(SysUser::getId))
                .stream()
                .filter(user -> {
                    if (dataScope.tenantWide()) {
                        return true;
                    }
                    if (dataScope.selfOnly()) {
                        return Objects.equals(user.getId(), dataScope.userId());
                    }
                    if (Objects.equals(user.getId(), dataScope.userId())) {
                        return true;
                    }
                    return user.getDeptId() != null && dataScope.deptIds().contains(user.getDeptId());
                })
                .map(SysUser::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private boolean canManageAllTenants(Optional<SysUser> currentUser, List<SysRole> roles) {
        if (currentUser.isEmpty() || roles == null || roles.isEmpty()) {
            return false;
        }
        return isPlatformTenant(currentUser.get().getTenantId()) && roles.stream().anyMatch(this::isPlatformRole);
    }

    private boolean isPlatformRole(SysRole role) {
        if (role == null) {
            return false;
        }
        return ACCESS_LEVEL_PLATFORM_ADMIN.equals(normalizeAccessLevel(role.getAccessLevel()))
                || ROLE_CODE_SUPER_ADMIN.equalsIgnoreCase(role.getCode());
    }

    public String resolveAccessLevel(List<SysRole> roles) {
        if (roles == null || roles.isEmpty()) {
            return ACCESS_LEVEL_TENANT_USER;
        }
        if (canManageAllTenants(currentUser(), roles)) {
            return ACCESS_LEVEL_PLATFORM_ADMIN;
        }
        if (roles.stream().anyMatch(role -> ACCESS_LEVEL_TENANT_ADMIN.equals(normalizeAccessLevel(role.getAccessLevel()))
                || ROLE_CODE_TENANT_ADMIN.equalsIgnoreCase(role.getCode()))) {
            return ACCESS_LEVEL_TENANT_ADMIN;
        }
        return ACCESS_LEVEL_TENANT_USER;
    }

    public String normalizeAccessLevel(String accessLevel) {
        if (accessLevel == null || accessLevel.isBlank()) {
            return ACCESS_LEVEL_TENANT_USER;
        }
        String normalized = accessLevel.trim().toUpperCase();
        return Set.of(ACCESS_LEVEL_PLATFORM_ADMIN, ACCESS_LEVEL_TENANT_ADMIN, ACCESS_LEVEL_TENANT_USER).contains(normalized)
                ? normalized
                : null;
    }

    private static String permissionKey(String moduleCode, String fieldKey) {
        return moduleCode + "::" + fieldKey;
    }

    private boolean isPlatformTenant(Long tenantId) {
        return Objects.equals(DEFAULT_PLATFORM_TENANT_ID, tenantId);
    }

    private int quotaLimit(SysTenant tenant, String quotaCode) {
        String normalized = quotaCode == null ? "" : quotaCode.trim().toUpperCase();
        return switch (normalized) {
            case "USER" -> numberValue(tenant.getMaxUserCount(), 0);
            case "ROLE" -> numberValue(tenant.getMaxRoleCount(), 0);
            case "FORM" -> numberValue(tenant.getMaxFormCount(), 0);
            case "PROCESS" -> numberValue(tenant.getMaxProcessCount(), 0);
            case "PROJECT" -> numberValue(tenant.getMaxProjectCount(), 0);
            default -> 0;
        };
    }

    private static int numberValue(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private String normalizeFeatureCode(String featureCode) {
        return featureCode == null ? "" : featureCode.trim().toUpperCase();
    }

    private static Map<String, Object> scopeOption(String code, String label, String description, boolean deptSelectable, int priority) {
        return Map.of(
                "code", code,
                "label", label,
                "description", description,
                "deptSelectable", deptSelectable,
                "priority", priority
        );
    }

    public record FieldAccess(boolean visible, boolean editable) {
        public FieldAccess {
            if (!visible) {
                editable = false;
            }
        }
    }

    public record AccessProfile(
            Long tenantId,
            DataScope dataScope,
            Map<String, Map<String, FieldAccess>> fieldPermissions
    ) {
    }

    public record DataScope(
            Long tenantId,
            boolean tenantAllowed,
            boolean tenantWide,
            boolean selfOnly,
            Long userId,
            Long deptId,
            Set<Long> deptIds,
            String scopeCode,
            int priority
    ) {
        public static DataScope fullTenant(Long tenantId) {
            return new DataScope(tenantId, true, true, false, null, null, Set.of(), "TENANT", 5);
        }

        public static DataScope fullTenant(Long tenantId, SysUser user, String scopeCode, int priority) {
            return new DataScope(tenantId, true, true, false, user.getId(), user.getDeptId(), Set.of(), scopeCode, priority);
        }

        public static DataScope forbidden(Long tenantId, SysUser user) {
            return new DataScope(tenantId, false, false, false, user.getId(), user.getDeptId(), Set.of(), "FORBIDDEN", 0);
        }

        public static DataScope selfOnly(Long tenantId, SysUser user, int priority) {
            return new DataScope(tenantId, true, false, true, user.getId(), user.getDeptId(), Set.of(), "SELF", priority);
        }

        public static DataScope deptScoped(Long tenantId, SysUser user, Set<Long> deptIds, String scopeCode, int priority) {
            return new DataScope(
                    tenantId,
                    true,
                    false,
                    false,
                    user.getId(),
                    user.getDeptId(),
                    deptIds == null ? Set.of() : Set.copyOf(deptIds),
                    scopeCode,
                    priority
            );
        }
    }
}
