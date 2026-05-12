package com.yanran.oa.modules.system.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.entity.SysMenu;
import com.yanran.oa.modules.system.entity.SysRoleMenu;
import com.yanran.oa.modules.system.entity.SysTenantMenuPermission;
import com.yanran.oa.modules.system.service.SysMenuService;
import com.yanran.oa.modules.system.service.SysRoleMenuService;
import com.yanran.oa.modules.system.service.SysTenantMenuPermissionService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Component
public class SystemSettingMenuInitializer implements ApplicationRunner {
    private static final Long PLATFORM_TENANT_ID = AccessControlService.DEFAULT_PLATFORM_TENANT_ID;
    private static final Long SYSTEM_ROOT_MENU_ID = 3L;
    private static final Long SYSTEM_SETTING_MENU_ID = 8L;

    private final SysMenuService menuService;
    private final SysRoleMenuService roleMenuService;
    private final SysTenantMenuPermissionService tenantMenuPermissionService;

    public SystemSettingMenuInitializer(
            SysMenuService menuService,
            SysRoleMenuService roleMenuService,
            SysTenantMenuPermissionService tenantMenuPermissionService
    ) {
        this.menuService = menuService;
        this.roleMenuService = roleMenuService;
        this.tenantMenuPermissionService = tenantMenuPermissionService;
    }

    @Override
    public void run(ApplicationArguments args) {
        TenantContext.runWithoutTenant(this::syncSystemSettingMenus);
    }

    @Transactional
    public void syncSystemSettingMenus() {
        SysMenu parentMenu = ensureMenu(
                menuService.getById(SYSTEM_SETTING_MENU_ID),
                menu -> {
                    menu.setId(SYSTEM_SETTING_MENU_ID);
                    menu.setTenantId(PLATFORM_TENANT_ID);
                    menu.setParentId(SYSTEM_ROOT_MENU_ID);
                    menu.setName("系统设置");
                    menu.setMenuName("系统设置");
                    menu.setPath("");
                    menu.setComponent("");
                    menu.setPerms("setting:view");
                    menu.setType(1);
                    menu.setMenuType(1);
                    menu.setIcon("Tools");
                    menu.setSort(4);
                    menu.setVisible(true);
                    menu.setEnabled(true);
                    menu.setDeleted(0);
                }
        );

        SysMenu dictMenu = ensureMenu(
                menuByPath("/system/setting"),
                menu -> applyChildMenu(
                        menu,
                        parentMenu.getId(),
                        "系统字典",
                        "/system/setting",
                        "system/setting/index",
                        "setting:view",
                        "Tools",
                        1
                )
        );
        SysMenu securityMenu = ensureMenu(
                menuByPath("/system/setting/security"),
                menu -> applyChildMenu(
                        menu,
                        parentMenu.getId(),
                        "安全治理",
                        "/system/setting/security",
                        "system/setting/security",
                        "setting:view",
                        "Lock",
                        2
                )
        );
        SysMenu auditMenu = ensureMenu(
                menuByPath("/system/setting/audit"),
                menu -> applyChildMenu(
                        menu,
                        parentMenu.getId(),
                        "操作审计",
                        "/system/setting/audit",
                        "system/setting/audit",
                        "setting:view",
                        "Document",
                        3
                )
        );

        syncRoleMenus(parentMenu.getId(), List.of(dictMenu.getId(), securityMenu.getId(), auditMenu.getId()));
        syncTenantMenuPermissions(parentMenu.getId(), List.of(dictMenu, securityMenu, auditMenu));
    }

    private SysMenu menuByPath(String path) {
        return menuService.getOne(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, PLATFORM_TENANT_ID)
                .eq(SysMenu::getPath, path)
                .last("limit 1"));
    }

    private SysMenu ensureMenu(SysMenu menu, Consumer<SysMenu> customizer) {
        boolean created = menu == null;
        SysMenu target = created ? new SysMenu() : menu;
        customizer.accept(target);
        if (created) {
            menuService.save(target);
            return target;
        }
        menuService.updateById(target);
        return target;
    }

    private void applyChildMenu(
            SysMenu menu,
            Long parentId,
            String name,
            String path,
            String component,
            String perms,
            String icon,
            int sort
    ) {
        menu.setTenantId(PLATFORM_TENANT_ID);
        menu.setParentId(parentId);
        menu.setName(name);
        menu.setMenuName(name);
        menu.setPath(path);
        menu.setComponent(component);
        menu.setPerms(perms);
        menu.setType(1);
        menu.setMenuType(1);
        menu.setIcon(icon);
        menu.setSort(sort);
        menu.setVisible(true);
        menu.setEnabled(true);
        menu.setDeleted(0);
    }

    private void syncRoleMenus(Long parentMenuId, List<Long> childMenuIds) {
        List<SysRoleMenu> parentRelations = roleMenuService.list(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getMenuId, parentMenuId));
        if (parentRelations.isEmpty()) {
            return;
        }
        Set<String> exists = roleMenuService.list(new LambdaQueryWrapper<SysRoleMenu>()
                        .in(SysRoleMenu::getRoleId, parentRelations.stream().map(SysRoleMenu::getRoleId).distinct().toList()))
                .stream()
                .map(item -> relationKey(item.getTenantId(), item.getRoleId(), item.getMenuId()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<SysRoleMenu> additions = new ArrayList<>();
        for (SysRoleMenu relation : parentRelations) {
            for (Long childMenuId : childMenuIds) {
                String key = relationKey(relation.getTenantId(), relation.getRoleId(), childMenuId);
                if (!exists.add(key)) {
                    continue;
                }
                SysRoleMenu target = new SysRoleMenu();
                target.setTenantId(relation.getTenantId());
                target.setRoleId(relation.getRoleId());
                target.setMenuId(childMenuId);
                additions.add(target);
            }
        }
        if (!additions.isEmpty()) {
            roleMenuService.saveBatch(additions);
        }
    }

    private void syncTenantMenuPermissions(Long parentMenuId, List<SysMenu> childMenus) {
        List<SysTenantMenuPermission> parentPermissions = tenantMenuPermissionService.list(new LambdaQueryWrapper<SysTenantMenuPermission>()
                .eq(SysTenantMenuPermission::getMenuId, parentMenuId));
        if (parentPermissions.isEmpty()) {
            return;
        }
        Map<Long, String> permissionCodeMap = childMenus.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(SysMenu::getId, item -> safe(item.getPerms())));
        Set<String> exists = tenantMenuPermissionService.list(new LambdaQueryWrapper<SysTenantMenuPermission>()
                        .in(SysTenantMenuPermission::getTenantId, parentPermissions.stream().map(SysTenantMenuPermission::getTenantId).distinct().toList()))
                .stream()
                .map(item -> relationKey(item.getTenantId(), null, item.getMenuId()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        List<SysTenantMenuPermission> additions = new ArrayList<>();
        for (SysTenantMenuPermission permission : parentPermissions) {
            for (SysMenu childMenu : childMenus) {
                String key = relationKey(permission.getTenantId(), null, childMenu.getId());
                if (!exists.add(key)) {
                    continue;
                }
                SysTenantMenuPermission target = new SysTenantMenuPermission();
                target.setTenantId(permission.getTenantId());
                target.setMenuId(childMenu.getId());
                target.setPermissionCode(permissionCodeMap.getOrDefault(childMenu.getId(), ""));
                additions.add(target);
            }
        }
        if (!additions.isEmpty()) {
            tenantMenuPermissionService.saveBatch(additions);
        }
    }

    private String relationKey(Long tenantId, Long roleId, Long menuId) {
        return String.valueOf(tenantId) + "::" + String.valueOf(roleId) + "::" + String.valueOf(menuId);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }
}
