package com.yanran.oa.modules.system.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.entity.SysMenu;
import com.yanran.oa.modules.system.entity.SysRole;
import com.yanran.oa.modules.system.entity.SysRoleMenu;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.service.SysMenuService;
import com.yanran.oa.modules.system.service.SysRoleMenuService;
import com.yanran.oa.modules.system.service.SysRoleService;
import com.yanran.oa.modules.system.service.SysUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
public class TenantDefaultRoleService {
    public static final String ROLE_CODE_ADMIN = AccessControlService.ROLE_CODE_TENANT_ADMIN;
    public static final String ROLE_CODE_EMPLOYEE = "TENANT_MEMBER";
    public static final String ROLE_NAME_ADMIN = "租户管理员";
    public static final String ROLE_NAME_EMPLOYEE = "员工";

    private static final Set<String> EMPLOYEE_PERMISSION_CODES = Set.of(
            "dashboard:view",
            "workflow:start",
            "workflow:task:view",
            "workflow:instance:view"
    );

    private final SysRoleService roleService;
    private final SysRoleMenuService roleMenuService;
    private final SysMenuService menuService;
    private final SysUserService userService;
    private final AccessControlService accessControlService;

    public TenantDefaultRoleService(
            SysRoleService roleService,
            SysRoleMenuService roleMenuService,
            SysMenuService menuService,
            SysUserService userService,
            AccessControlService accessControlService
    ) {
        this.roleService = roleService;
        this.roleMenuService = roleMenuService;
        this.menuService = menuService;
        this.userService = userService;
        this.accessControlService = accessControlService;
    }

    @Transactional
    public DefaultRoleBundle ensureDefaultRoles(Long tenantId) {
        return TenantContext.callWithoutTenant(() -> {
            SysRole adminRole = ensureRole(
                    tenantId,
                    ROLE_CODE_ADMIN,
                    ROLE_NAME_ADMIN,
                    AccessControlService.ACCESS_LEVEL_TENANT_ADMIN,
                    "TENANT"
            );
            SysRole employeeRole = ensureRole(
                    tenantId,
                    ROLE_CODE_EMPLOYEE,
                    ROLE_NAME_EMPLOYEE,
                    AccessControlService.ACCESS_LEVEL_TENANT_USER,
                    "SELF"
            );
            syncRoleMenus(tenantId, adminRole.getId(), adminMenuIds(tenantId));
            syncRoleMenus(tenantId, employeeRole.getId(), employeeMenuIds(tenantId));
            return new DefaultRoleBundle(adminRole, employeeRole);
        });
    }

    public List<Long> suggestedRoleIdsForNewUser(Long tenantId) {
        return TenantContext.callWithoutTenant(() -> {
            DefaultRoleBundle bundle = ensureDefaultRoles(tenantId);
            return isFirstUserForTenant(tenantId)
                    ? List.of(bundle.adminRole().getId())
                    : List.of(bundle.employeeRole().getId());
        });
    }

    public boolean isFirstUserForTenant(Long tenantId) {
        return TenantContext.callWithoutTenant(() -> userService.count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, tenantId)) <= 0);
    }

    public boolean isProtectedRole(SysRole role) {
        return role != null && isProtectedRoleCode(role.getCode());
    }

    public boolean isProtectedRoleCode(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        String normalized = code.trim().toUpperCase();
        return ROLE_CODE_ADMIN.equalsIgnoreCase(normalized) || ROLE_CODE_EMPLOYEE.equalsIgnoreCase(normalized);
    }

    private SysRole ensureRole(Long tenantId, String code, String name, String accessLevel, String dataScope) {
        SysRole role = roleService.getOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getTenantId, tenantId)
                .eq(SysRole::getCode, code)
                .last("limit 1"));
        if (role == null) {
            role = new SysRole();
            role.setTenantId(tenantId);
            role.setCode(code);
            role.setName(name);
            role.setRoleCode(tenantId + "_" + code);
            role.setRoleName(name);
            role.setAccessLevel(accessLevel);
            role.setDataScope(dataScope);
            role.setEnabled(true);
            role.setDeleted(0);
            roleService.save(role);
            return role;
        }
        boolean changed = !Objects.equals(role.getName(), name)
                || !Objects.equals(role.getRoleCode(), tenantId + "_" + code)
                || !Objects.equals(role.getRoleName(), name)
                || !Objects.equals(role.getAccessLevel(), accessLevel)
                || !Objects.equals(role.getDataScope(), dataScope)
                || !Boolean.TRUE.equals(role.getEnabled());
        role.setName(name);
        role.setRoleCode(tenantId + "_" + code);
        role.setRoleName(name);
        role.setAccessLevel(accessLevel);
        role.setDataScope(dataScope);
        role.setEnabled(true);
        if (changed) {
            roleService.updateById(role);
        }
        return role;
    }

    private void syncRoleMenus(Long tenantId, Long roleId, List<Long> targetMenuIds) {
        List<Long> currentMenuIds = roleMenuService.list(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getTenantId, tenantId)
                .eq(SysRoleMenu::getRoleId, roleId))
                .stream()
                .map(SysRoleMenu::getMenuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<Long> normalizedTargetIds = targetMenuIds == null ? List.of() : targetMenuIds.stream().filter(Objects::nonNull).distinct().toList();
        if (new LinkedHashSet<>(currentMenuIds).equals(new LinkedHashSet<>(normalizedTargetIds))) {
            return;
        }
        roleMenuService.remove(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getTenantId, tenantId)
                .eq(SysRoleMenu::getRoleId, roleId));
        if (normalizedTargetIds.isEmpty()) {
            return;
        }
        List<SysRoleMenu> relations = normalizedTargetIds.stream()
                .map(menuId -> {
                    SysRoleMenu relation = new SysRoleMenu();
                    relation.setTenantId(tenantId);
                    relation.setRoleId(roleId);
                    relation.setMenuId(menuId);
                    return relation;
                })
                .toList();
        roleMenuService.saveBatch(relations);
    }

    private List<Long> adminMenuIds(Long tenantId) {
        Set<Long> allowedIds = new LinkedHashSet<>(accessControlService.tenantEnabledMenuIds(tenantId));
        return menuService.listByIds(allowedIds).stream()
                .filter(menu -> Boolean.TRUE.equals(menu.getEnabled()))
                .filter(this::tenantAdminMenuAllowed)
                .map(SysMenu::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private boolean tenantAdminMenuAllowed(SysMenu menu) {
        if (menu == null) {
            return false;
        }
        String path = safe(menu.getPath());
        String perms = safe(menu.getPerms());
        if ("/system/tenants".equals(path) || "/system/menus".equals(path)) {
            return false;
        }
        if ("platform:view".equals(perms)) {
            return false;
        }
        return !perms.startsWith("tenant:") && !perms.startsWith("menu:");
    }

    private List<Long> employeeMenuIds(Long tenantId) {
        Set<Long> allowedIds = new LinkedHashSet<>(accessControlService.tenantEnabledMenuIds(tenantId));
        return menuService.listByIds(allowedIds).stream()
                .filter(menu -> Boolean.TRUE.equals(menu.getEnabled()))
                .filter(menu -> EMPLOYEE_PERMISSION_CODES.contains(safe(menu.getPerms())))
                .map(SysMenu::getId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public record DefaultRoleBundle(SysRole adminRole, SysRole employeeRole) {
    }
}
