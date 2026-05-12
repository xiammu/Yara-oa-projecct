package com.yanran.oa.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yanran.oa.common.security.AuditOperation;
import com.yanran.oa.common.security.FieldPermissionCheck;
import com.yanran.oa.common.security.FieldPermissionResponse;
import com.yanran.oa.common.security.RequirePermission;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.entity.SysDept;
import com.yanran.oa.modules.system.entity.SysMenu;
import com.yanran.oa.modules.system.entity.SysOption;
import com.yanran.oa.modules.system.entity.SysOperationLog;
import com.yanran.oa.modules.system.entity.SysRole;
import com.yanran.oa.modules.system.entity.SysRoleDept;
import com.yanran.oa.modules.system.entity.SysRoleFieldPermission;
import com.yanran.oa.modules.system.entity.SysRoleMenu;
import com.yanran.oa.modules.system.entity.SysPackage;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.entity.SysTenantMenuPermission;
import com.yanran.oa.modules.system.entity.SysUser;
import com.yanran.oa.modules.system.entity.SysUserRole;
import com.yanran.oa.modules.system.entity.SysUserTenant;
import com.yanran.oa.modules.auth.service.SysAuthTokenService;
import com.yanran.oa.modules.system.service.SysDeptService;
import com.yanran.oa.modules.system.service.SysMenuService;
import com.yanran.oa.modules.system.service.SysOptionService;
import com.yanran.oa.modules.system.service.SysOperationLogService;
import com.yanran.oa.modules.system.service.SysRoleDeptService;
import com.yanran.oa.modules.system.service.SysRoleFieldPermissionService;
import com.yanran.oa.modules.system.service.SysRoleMenuService;
import com.yanran.oa.modules.system.service.SysRoleService;
import com.yanran.oa.modules.system.service.SysTenantService;
import com.yanran.oa.modules.system.service.SysTenantMenuPermissionService;
import com.yanran.oa.modules.system.service.SysUserRoleService;
import com.yanran.oa.modules.system.service.SysUserService;
import com.yanran.oa.modules.system.service.SysUserTenantService;
import com.yanran.oa.modules.system.support.AccessControlService;
import com.yanran.oa.modules.system.support.FieldPermissionMetadataService;
import com.yanran.oa.modules.system.support.TenantDefaultRoleService;
import com.yanran.oa.modules.system.support.TenantIdentityService;
import com.yanran.oa.modules.system.support.TenantSubscriptionService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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

@RestController
@RequestMapping("/api/system")
@Validated
public class SystemManagementController {
    private static final String PLATFORM_CONFIG_TYPE_CODE = "platform_config";
    private static final String PLATFORM_CONFIG_TYPE_NAME = "平台参数";
    private static final String SYSTEM_NAME_ITEM_VALUE = "system_name";
    private static final String WORKBENCH_WELCOME_TITLE_ITEM_VALUE = "workbench_welcome_title";
    private static final String WORKBENCH_WELCOME_DESC_ITEM_VALUE = "workbench_welcome_desc";
    private static final String WORKBENCH_ILLUSTRATION_ITEM_VALUE = "workbench_illustration_url";
    private static final String LOGIN_PAGE_SLOGAN_ITEM_VALUE = "login_page_slogan";
    private static final String LOGIN_PAGE_DESC_ITEM_VALUE = "login_page_desc";
    private static final String LOGIN_FORM_TITLE_ITEM_VALUE = "login_form_title";
    private static final String LOGIN_TIP_ITEM_VALUE = "login_tip";
    private static final String LOGIN_BTN_TEXT_ITEM_VALUE = "login_btn_text";
    private static final String LOGIN_SLIDE_TIP_ITEM_VALUE = "login_slide_tip";
    private static final String LOGIN_TAB_SMS_ITEM_VALUE = "login_tab_sms";
    private static final String LOGIN_TAB_PASSWORD_ITEM_VALUE = "login_tab_password";
    private static final String LOGIN_TAB_REGISTER_ITEM_VALUE = "login_tab_register";
    private static final String LOGIN_WECHAT_ENTRY_TEXT_ITEM_VALUE = "login_wechat_entry_text";
    private static final String LOGIN_MOBILE_PLACEHOLDER_ITEM_VALUE = "login_mobile_placeholder";
    private static final String LOGIN_ACCOUNT_PLACEHOLDER_ITEM_VALUE = "login_account_placeholder";
    private static final String LOGIN_PASSWORD_PLACEHOLDER_ITEM_VALUE = "login_password_placeholder";
    private static final String LOGIN_CODE_PLACEHOLDER_ITEM_VALUE = "login_code_placeholder";
    private static final String LOGIN_REGISTER_TIP_ITEM_VALUE = "login_register_tip";
    private static final String DEFAULT_SYSTEM_NAME = "Yara ERP";
    private static final String DEFAULT_WORKBENCH_WELCOME_TITLE = "欢迎进入智慧工地中台";
    private static final String DEFAULT_WORKBENCH_WELCOME_DESC = "当前是最小可运行版本，已经接通登录、用户管理和项目入口，适合先联调基础链路。";
    private static final String DEFAULT_WORKBENCH_ILLUSTRATION_URL = "";
    private static final String DEFAULT_LOGIN_PAGE_SLOGAN = "多租户 SaaS 数字化管理平台";
    private static final String DEFAULT_LOGIN_PAGE_DESC = "支持短信验证码登录、账号密码登录与注册加入，登录后按企业独立隔离。";
    private static final String DEFAULT_LOGIN_FORM_TITLE = "登录 Yara OA+ERP";
    private static final String DEFAULT_LOGIN_TIP = "登录后可切换企业";
    private static final String DEFAULT_LOGIN_BTN_TEXT = "登录";
    private static final String DEFAULT_LOGIN_SLIDE_TIP = "拖动滑块完成安全验证";
    private static final String DEFAULT_LOGIN_TAB_SMS = "短信登录";
    private static final String DEFAULT_LOGIN_TAB_PASSWORD = "账号密码登录";
    private static final String DEFAULT_LOGIN_TAB_REGISTER = "注册加入";
    private static final String DEFAULT_LOGIN_WECHAT_ENTRY_TEXT = "微信快捷登录";
    private static final String DEFAULT_LOGIN_MOBILE_PLACEHOLDER = "请输入手机号";
    private static final String DEFAULT_LOGIN_ACCOUNT_PLACEHOLDER = "请输入账号/手机号/邮箱";
    private static final String DEFAULT_LOGIN_PASSWORD_PLACEHOLDER = "请输入密码";
    private static final String DEFAULT_LOGIN_CODE_PLACEHOLDER = "请输入短信验证码";
    private static final String DEFAULT_LOGIN_REGISTER_TIP = "未开放企业编码加入时，可联系管理员通过手机号邀请。";
    private static final int USER_STATUS_ON_JOB = 1;
    private static final String ORG_CATEGORY_INTERNAL = "INTERNAL";
    private static final String ORG_CATEGORY_EXTERNAL = "EXTERNAL";
    private static final String ORG_TYPE_GROUP = "GROUP";
    private static final String ORG_TYPE_BRANCH_COMPANY = "BRANCH_COMPANY";
    private static final String ORG_TYPE_FUNCTIONAL_DEPT = "FUNCTIONAL_DEPT";
    private static final String ORG_TYPE_PROJECT_TEAM = "PROJECT_TEAM";
    private static final String ORG_TYPE_CONSTRUCTION_UNIT = "CONSTRUCTION_UNIT";
    private static final String ORG_TYPE_SUPERVISION_UNIT = "SUPERVISION_UNIT";
    private static final String ORG_TYPE_SUPPLIER = "SUPPLIER";
    private static final Set<String> INTERNAL_ORG_TYPES = Set.of(
            ORG_TYPE_GROUP,
            ORG_TYPE_BRANCH_COMPANY,
            ORG_TYPE_FUNCTIONAL_DEPT,
            ORG_TYPE_PROJECT_TEAM
    );
    private static final Set<String> EXTERNAL_ORG_TYPES = Set.of(
            ORG_TYPE_CONSTRUCTION_UNIT,
            ORG_TYPE_SUPERVISION_UNIT,
            ORG_TYPE_SUPPLIER
    );
    private static final Map<String, Set<String>> INTERNAL_PARENT_RULES = Map.of(
            ORG_TYPE_GROUP, Set.of(),
            ORG_TYPE_BRANCH_COMPANY, Set.of(ORG_TYPE_GROUP),
            ORG_TYPE_FUNCTIONAL_DEPT, Set.of(ORG_TYPE_GROUP, ORG_TYPE_BRANCH_COMPANY),
            ORG_TYPE_PROJECT_TEAM, Set.of(ORG_TYPE_GROUP, ORG_TYPE_BRANCH_COMPANY, ORG_TYPE_FUNCTIONAL_DEPT)
    );
    private static final Set<String> EXTERNAL_PARENT_INTERNAL_TYPES = Set.of(
            ORG_TYPE_GROUP,
            ORG_TYPE_BRANCH_COMPANY,
            ORG_TYPE_PROJECT_TEAM
    );

    private final SysTenantService tenantService;
    private final SysDeptService deptService;
    private final SysRoleService roleService;
    private final SysMenuService menuService;
    private final SysOptionService optionService;
    private final SysUserService userService;
    private final SysUserRoleService userRoleService;
    private final SysTenantMenuPermissionService tenantMenuPermissionService;
    private final SysRoleMenuService roleMenuService;
    private final SysRoleDeptService roleDeptService;
    private final SysRoleFieldPermissionService roleFieldPermissionService;
    private final SysOperationLogService operationLogService;
    private final AccessControlService accessControlService;
    private final FieldPermissionMetadataService fieldPermissionMetadataService;
    private final TenantDefaultRoleService tenantDefaultRoleService;
    private final TenantSubscriptionService tenantSubscriptionService;
    private final TenantIdentityService tenantIdentityService;
    private final SysUserTenantService userTenantService;
    private final SysAuthTokenService authTokenService;

    public SystemManagementController(
            SysTenantService tenantService,
            SysDeptService deptService,
            SysRoleService roleService,
            SysMenuService menuService,
            SysOptionService optionService,
            SysUserService userService,
            SysUserRoleService userRoleService,
            SysTenantMenuPermissionService tenantMenuPermissionService,
            SysRoleMenuService roleMenuService,
            SysRoleDeptService roleDeptService,
            SysRoleFieldPermissionService roleFieldPermissionService,
            SysOperationLogService operationLogService,
            AccessControlService accessControlService,
            FieldPermissionMetadataService fieldPermissionMetadataService,
            TenantDefaultRoleService tenantDefaultRoleService,
            TenantSubscriptionService tenantSubscriptionService,
            TenantIdentityService tenantIdentityService,
            SysUserTenantService userTenantService,
            SysAuthTokenService authTokenService
    ) {
        this.tenantService = tenantService;
        this.deptService = deptService;
        this.roleService = roleService;
        this.menuService = menuService;
        this.optionService = optionService;
        this.userService = userService;
        this.userRoleService = userRoleService;
        this.tenantMenuPermissionService = tenantMenuPermissionService;
        this.roleMenuService = roleMenuService;
        this.roleDeptService = roleDeptService;
        this.roleFieldPermissionService = roleFieldPermissionService;
        this.operationLogService = operationLogService;
        this.accessControlService = accessControlService;
        this.fieldPermissionMetadataService = fieldPermissionMetadataService;
        this.tenantDefaultRoleService = tenantDefaultRoleService;
        this.tenantSubscriptionService = tenantSubscriptionService;
        this.tenantIdentityService = tenantIdentityService;
        this.userTenantService = userTenantService;
        this.authTokenService = authTokenService;
    }

    @GetMapping("/session")
    public Map<String, Object> session() {
        Optional<SysUser> currentUser = accessControlService.currentUser();
        Long tenantId = currentTenantId();
        List<Map<String, Object>> tenants = accessibleEnabledTenantMaps();
        Set<String> menuPaths = new LinkedHashSet<>(accessControlService.currentMenuPaths());
        Set<String> permissionKeys = new LinkedHashSet<>(accessControlService.currentPermissions());
        if (menuPaths.isEmpty() && accessControlService.canManageAllTenants()) {
            menuPaths.add("/system/dashboard");
        }

        Map<String, Object> user = currentUser
                .map(item -> Map.<String, Object>of(
                        "id", item.getId(),
                        "tenantId", tenantIdentityService.toExternalTenantId(item.getTenantId()),
                        "username", item.getUsername(),
                        "realName", safe(item.getRealName()),
                        "deptId", item.getDeptId() == null ? 0L : item.getDeptId()
                ))
                .orElseGet(Map::of);

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("user", user);
        data.put("tenants", tenants);
        data.put("systemName", resolveSystemName());
        data.put("menuPaths", menuPaths);
        data.put("permissionKeys", permissionKeys);
        data.put("fieldPermissions", fieldPermissionMap(accessControlService.currentFieldPermissions()));
        data.put("dataScope", Map.of(
                "scopeCode", accessControlService.currentAccessProfile().dataScope().scopeCode(),
                "priority", accessControlService.currentAccessProfile().dataScope().priority()
        ));
        data.put("platformAdmin", accessControlService.canManageAllTenants());
        data.put("accessLevel", accessControlService.currentAccessLevel());
        data.put("tenantPackage", accessControlService.tenantPackageInfo(tenantId));
        data.put("securityProfile", accessControlService.tenantSecurityProfile(tenantId));
        return ok(data);
    }

    @GetMapping("/public-config")
    public Map<String, Object> publicConfig() {
        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("systemName", resolveSystemName());
        data.put("workbenchWelcomeTitle", resolvePlatformConfigValue(WORKBENCH_WELCOME_TITLE_ITEM_VALUE, DEFAULT_WORKBENCH_WELCOME_TITLE));
        data.put("workbenchWelcomeDesc", resolvePlatformConfigValue(WORKBENCH_WELCOME_DESC_ITEM_VALUE, DEFAULT_WORKBENCH_WELCOME_DESC));
        data.put("workbenchIllustrationUrl", resolvePlatformConfigValue(WORKBENCH_ILLUSTRATION_ITEM_VALUE, DEFAULT_WORKBENCH_ILLUSTRATION_URL));
        data.put("loginPageSlogan", resolvePlatformConfigValue(LOGIN_PAGE_SLOGAN_ITEM_VALUE, DEFAULT_LOGIN_PAGE_SLOGAN));
        data.put("loginPageDesc", resolvePlatformConfigValue(LOGIN_PAGE_DESC_ITEM_VALUE, DEFAULT_LOGIN_PAGE_DESC));
        data.put("loginFormTitle", resolvePlatformConfigValue(LOGIN_FORM_TITLE_ITEM_VALUE, DEFAULT_LOGIN_FORM_TITLE));
        data.put("loginTip", resolvePlatformConfigValue(LOGIN_TIP_ITEM_VALUE, DEFAULT_LOGIN_TIP));
        data.put("loginBtnText", resolvePlatformConfigValue(LOGIN_BTN_TEXT_ITEM_VALUE, DEFAULT_LOGIN_BTN_TEXT));
        data.put("loginSlideTip", resolvePlatformConfigValue(LOGIN_SLIDE_TIP_ITEM_VALUE, DEFAULT_LOGIN_SLIDE_TIP));
        data.put("loginTabSms", resolvePlatformConfigValue(LOGIN_TAB_SMS_ITEM_VALUE, DEFAULT_LOGIN_TAB_SMS));
        data.put("loginTabPassword", resolvePlatformConfigValue(LOGIN_TAB_PASSWORD_ITEM_VALUE, DEFAULT_LOGIN_TAB_PASSWORD));
        data.put("loginTabRegister", resolvePlatformConfigValue(LOGIN_TAB_REGISTER_ITEM_VALUE, DEFAULT_LOGIN_TAB_REGISTER));
        data.put("loginWechatEntryText", resolvePlatformConfigValue(LOGIN_WECHAT_ENTRY_TEXT_ITEM_VALUE, DEFAULT_LOGIN_WECHAT_ENTRY_TEXT));
        data.put("loginMobilePlaceholder", resolvePlatformConfigValue(LOGIN_MOBILE_PLACEHOLDER_ITEM_VALUE, DEFAULT_LOGIN_MOBILE_PLACEHOLDER));
        data.put("loginAccountPlaceholder", resolvePlatformConfigValue(LOGIN_ACCOUNT_PLACEHOLDER_ITEM_VALUE, DEFAULT_LOGIN_ACCOUNT_PLACEHOLDER));
        data.put("loginPasswordPlaceholder", resolvePlatformConfigValue(LOGIN_PASSWORD_PLACEHOLDER_ITEM_VALUE, DEFAULT_LOGIN_PASSWORD_PLACEHOLDER));
        data.put("loginCodePlaceholder", resolvePlatformConfigValue(LOGIN_CODE_PLACEHOLDER_ITEM_VALUE, DEFAULT_LOGIN_CODE_PLACEHOLDER));
        data.put("loginRegisterTip", resolvePlatformConfigValue(LOGIN_REGISTER_TIP_ITEM_VALUE, DEFAULT_LOGIN_REGISTER_TIP));
        return ok(data);
    }

    @GetMapping("/tenants")
    @RequirePermission(value = {"tenant:manage"}, message = "无权查看租户数据")
    public Map<String, Object> tenantList(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "ENABLED") String status
    ) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理租户");
        }
        String normalizedStatus = normalizeTenantListStatus(status);
        LambdaQueryWrapper<SysTenant> wrapper = buildTenantKeywordWrapper(keyword);
        if ("ENABLED".equals(normalizedStatus)) {
            wrapper.eq(SysTenant::getEnabled, true);
        } else if ("DISABLED".equals(normalizedStatus)) {
            wrapper.eq(SysTenant::getEnabled, false);
        }
        wrapper.orderByDesc(SysTenant::getEnabled).orderByAsc(SysTenant::getId);
        IPage<SysTenant> result = tenantService.page(new Page<>(page, pageSize), wrapper);
        List<Map<String, Object>> list = result.getRecords().stream().<Map<String, Object>>map(tenant -> {
            Long externalTenantId = tenantIdentityService.externalTenantIdOf(tenant);
            LinkedHashMap<String, Object> item = new LinkedHashMap<>();
            item.put("id", externalTenantId);
            item.put("name", tenant.getName());
            item.put("code", tenant.getCode());
            item.put("contactName", safe(tenant.getContactName()));
            item.put("contactMobile", safe(tenant.getContactMobile()));
            item.put("currentPackageId", tenant.getCurrentPackageId() == null ? 0L : tenant.getCurrentPackageId());
            item.put("packageCode", safe(tenant.getPackageCode()));
            item.put("packageName", safe(tenant.getPackageName()));
            item.put("packageStatus", safe(tenant.getPackageStatus()));
            item.put("maxUserCount", tenant.getMaxUserCount() == null ? 0 : tenant.getMaxUserCount());
            item.put("maxRoleCount", tenant.getMaxRoleCount() == null ? 0 : tenant.getMaxRoleCount());
            item.put("maxFormCount", tenant.getMaxFormCount() == null ? 0 : tenant.getMaxFormCount());
            item.put("maxProcessCount", tenant.getMaxProcessCount() == null ? 0 : tenant.getMaxProcessCount());
            item.put("maxProjectCount", tenant.getMaxProjectCount() == null ? 0 : tenant.getMaxProjectCount());
            item.put("approvalCenterEnabled", Boolean.TRUE.equals(tenant.getApprovalCenterEnabled()));
            item.put("projectEnabled", Boolean.TRUE.equals(tenant.getProjectEnabled()));
            item.put("operationAuditEnabled", Boolean.TRUE.equals(tenant.getOperationAuditEnabled()));
            item.put("threeMemberSeparationEnabled", Boolean.TRUE.equals(tenant.getThreeMemberSeparationEnabled()));
            item.put("privilegeGuardEnabled", Boolean.TRUE.equals(tenant.getPrivilegeGuardEnabled()));
            item.put("cryptoMode", safe(tenant.getCryptoMode()));
            item.put("menuPermissionConfigured", Boolean.TRUE.equals(tenant.getMenuPermissionConfigured()));
            item.put("trialStartTime", TenantSubscriptionService.format(tenant.getTrialStartTime()));
            item.put("trialEndTime", TenantSubscriptionService.format(tenant.getTrialEndTime()));
            item.put("expireTime", TenantSubscriptionService.format(tenant.getExpireTime()));
            item.put("lastPaidTime", TenantSubscriptionService.format(tenant.getLastPaidTime()));
            item.put("enabled", Boolean.TRUE.equals(tenant.getEnabled()));
            return item;
        }).toList();
        long enabledCount = tenantService.count(buildTenantKeywordWrapper(keyword).eq(SysTenant::getEnabled, true));
        long disabledCount = tenantService.count(buildTenantKeywordWrapper(keyword).eq(SysTenant::getEnabled, false));
        return ok(Map.of(
                "list", list,
                "total", result.getTotal(),
                "status", normalizedStatus,
                "summary", Map.of(
                        "enabledCount", enabledCount,
                        "disabledCount", disabledCount,
                        "deletedCount", 0
                )
        ));
    }

    @GetMapping("/tenants/options")
    public Map<String, Object> tenantOptions() {
        return ok(Map.of("list", accessibleTenantMaps()));
    }

    @GetMapping("/tenants/menu-tree")
    @RequirePermission(value = {"tenant:manage"}, message = "无权查看租户菜单功能树")
    public Map<String, Object> tenantMenuTree() {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理租户菜单");
        }
        List<SysMenu> menus = platformMenus();
        return ok(Map.of(
                "list", buildMenuTree(menus),
                "defaultCheckedMenuIds", menus.stream().map(SysMenu::getId).toList()
        ));
    }

    @GetMapping("/tenants/{id}/menu-permissions")
    @RequirePermission(value = {"tenant:manage"}, message = "无权查看租户菜单功能配置")
    public Map<String, Object> tenantMenuPermissions(@PathVariable Long id) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理租户菜单");
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(id);
        if (tenant == null) {
            return fail("租户不存在");
        }
        List<SysMenu> menus = platformMenus();
        List<Long> defaultMenuIds = menus.stream().map(SysMenu::getId).toList();
        List<Long> menuIds = tenantMenuPermissionRows(id).stream()
                .map(SysTenantMenuPermission::getMenuId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        return ok(Map.of(
                "configured", Boolean.TRUE.equals(tenant.getMenuPermissionConfigured()),
                "menuIds", Boolean.TRUE.equals(tenant.getMenuPermissionConfigured()) ? menuIds : defaultMenuIds
        ));
    }

    @PutMapping("/tenants/{id}/menu-permissions")
    @Transactional
    @RequirePermission(value = {"tenant:update"}, message = "无权维护租户菜单功能配置")
    @AuditOperation(module = "tenant", action = "menu-config", name = "维护租户菜单功能配置", bizType = "TENANT", permission = "tenant:update")
    public Map<String, Object> saveTenantMenuPermissions(@PathVariable Long id, @Valid @RequestBody TenantMenuPermissionReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理租户菜单");
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(id);
        if (tenant == null) {
            return fail("租户不存在");
        }
        String validationError = validateTenantMenuIds(req.menuIds());
        if (validationError != null) {
            return fail(validationError);
        }
        saveTenantMenuPermissions(tenant, req.menuIds(), true);
        tenantDefaultRoleService.ensureDefaultRoles(id);
        return ok(Map.of(
                "menuIds", tenantMenuPermissionRows(id).stream().map(SysTenantMenuPermission::getMenuId).distinct().toList()
        ));
    }

    @PostMapping("/tenants")
    @Transactional
    @RequirePermission(value = {"tenant:create"}, message = "无权新增租户")
    @AuditOperation(module = "tenant", action = "create", name = "新增租户", bizType = "TENANT", permission = "tenant:create")
    public Map<String, Object> createTenant(@Valid @RequestBody TenantReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理租户");
        }
        if (tenantService.count(new LambdaQueryWrapper<SysTenant>().eq(SysTenant::getCode, req.code().trim())) > 0) {
            return fail("租户编码已存在");
        }
        SysPackage selectedPackage = resolveTenantPackage(req.packageId(), req.packageCode());
        if (req.packageId() != null && selectedPackage == null) {
            return fail("套餐不存在或已停用");
        }
        String menuValidationError = validateTenantMenuIds(req.menuIds());
        if (menuValidationError != null) {
            return fail(menuValidationError);
        }
        SysTenant tenant = new SysTenant();
        applyTenantReq(tenant, req, selectedPackage);
        tenant.setTenantId(tenantIdentityService.generateUniqueExternalTenantId());
        tenantService.save(tenant);
        saveTenantMenuPermissions(tenant, req.menuIds(), req.menuIds() != null);
        tenantDefaultRoleService.ensureDefaultRoles(tenant.getTenantId());
        return ok(Map.of("id", tenantIdentityService.externalTenantIdOf(tenant)));
    }

    @PutMapping("/tenants/{id}")
    @RequirePermission(value = {"tenant:update"}, message = "无权编辑租户")
    @AuditOperation(module = "tenant", action = "update", name = "编辑租户", bizType = "TENANT", permission = "tenant:update")
    public Map<String, Object> updateTenant(@PathVariable Long id, @Valid @RequestBody TenantReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理租户");
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(id);
        if (tenant == null) {
            return fail("租户不存在");
        }
        if (tenantService.count(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getCode, req.code().trim())
                .ne(SysTenant::getTenantId, id)) > 0) {
            return fail("租户编码已存在");
        }
        SysPackage selectedPackage = resolveTenantPackage(req.packageId(), req.packageCode());
        if (req.packageId() != null && selectedPackage == null) {
            return fail("套餐不存在或已停用");
        }
        String menuValidationError = validateTenantMenuIds(req.menuIds());
        if (menuValidationError != null) {
            return fail(menuValidationError);
        }
        applyTenantReq(tenant, req, selectedPackage);
        tenantService.updateById(tenant);
        if (req.menuIds() != null) {
            saveTenantMenuPermissions(tenant, req.menuIds(), true);
        }
        tenantDefaultRoleService.ensureDefaultRoles(tenant.getTenantId());
        return ok(Map.of());
    }

    @PutMapping("/tenants/{id}/status")
    @RequirePermission(value = {"tenant:status"}, message = "无权变更租户状态")
    @AuditOperation(module = "tenant", action = "status", name = "变更租户状态", bizType = "TENANT", permission = "tenant:status")
    public Map<String, Object> tenantStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理租户");
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(id);
        if (tenant == null) {
            return fail("租户不存在");
        }
        tenant.setEnabled(req.enabled());
        tenantService.updateById(tenant);
        return ok(Map.of());
    }

    @PostMapping("/tenants/{id}/login")
    @Transactional
    @RequirePermission(value = {"tenant:manage"}, message = "无权进入租户后台")
    @AuditOperation(module = "tenant", action = "login-tenant", name = "平台管理员登录租户", bizType = "TENANT", permission = "tenant:manage")
    public Map<String, Object> loginTenant(@PathVariable Long id, HttpServletRequest request) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可执行登录租户");
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(id);
        if (tenant == null || !Boolean.TRUE.equals(tenant.getEnabled())) {
            return fail("目标租户不存在或已停用");
        }
        Optional<SysUser> currentUserOptional = accessControlService.currentUser();
        if (currentUserOptional.isEmpty()) {
            return fail("当前用户不存在");
        }
        SysUser currentUser = currentUserOptional.get();
        SysUser tenantScopedUser = ensureTenantScopedUser(currentUser, tenant.getTenantId());
        ensureUserTenantBinding(currentUser.getId(), tenant.getTenantId(), "PERMANENT");
        ensureUserTenantBinding(tenantScopedUser.getId(), tenant.getTenantId(), "PERMANENT");

        TenantDefaultRoleService.DefaultRoleBundle roleBundle = tenantDefaultRoleService.ensureDefaultRoles(tenant.getTenantId());
        saveUserRoles(tenant.getTenantId(), tenantScopedUser.getId(), List.of(roleBundle.adminRole().getId()));

        String authorization = request.getHeader("Authorization");
        String token = resolveBearerToken(authorization);
        if (token != null) {
            authTokenService.switchTenant(token, tenant.getTenantId());
        }

        LinkedHashMap<String, Object> data = new LinkedHashMap<>();
        data.put("tenantId", tenant.getTenantId());
        data.put("tenantName", safe(tenant.getName()));
        data.put("relationType", "PERMANENT");
        return ok(data);
    }

    @GetMapping("/depts/tree")
    @RequirePermission(value = {"dept:manage"}, message = "无权查看部门数据")
    public Map<String, Object> deptTree() {
        Long tenantId = currentTenantId();
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(tenantId);
        if (!dataScope.tenantAllowed()) {
            return ok(Map.of("list", List.of(), "users", List.of()));
        }
        List<SysDept> list = deptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId));
        if (!dataScope.tenantWide()) {
            Set<Long> visibleDeptIds = dataScope.selfOnly()
                    ? accessControlService.deptIdsWithAncestors(tenantId, dataScope.deptId() == null ? Set.of() : Set.of(dataScope.deptId()))
                    : accessControlService.deptIdsWithAncestors(tenantId, dataScope.deptIds());
            list = list.stream().filter(dept -> visibleDeptIds.contains(dept.getId())).toList();
        }
        return ok(Map.of(
                "list", buildDeptTree(list),
                "users", deptLeaderOptions(tenantId)
        ));
    }

    @PostMapping("/depts")
    @RequirePermission(value = {"dept:create"}, message = "无权新增部门")
    @AuditOperation(module = "dept", action = "create", name = "新增部门", bizType = "DEPT", permission = "dept:create")
    public Map<String, Object> createDept(@Valid @RequestBody DeptReq req) {
        Long tenantId = currentTenantId();
        if (!ensureTenantAccessible(tenantId)) {
            return fail("当前租户不可操作");
        }
        Long parentId = req.parentId() == null ? 0L : req.parentId();
        SysDept parentDept = null;
        if (parentId > 0) {
            parentDept = deptService.getById(parentId);
            if (parentDept == null || !Objects.equals(parentDept.getTenantId(), tenantId)) {
                return fail("上级组织不存在");
            }
        }
        String normalizedCategory = normalizeOrgCategory(req.orgCategory());
        String normalizedType = normalizeOrgType(req.orgType());
        String ruleError = validateDeptRule(null, normalizedCategory, normalizedType, parentDept);
        if (ruleError != null) {
            return fail(ruleError);
        }
        if (!deptLeaderValid(tenantId, req.leaderUserId(), normalizedCategory)) {
            return fail("内部组织负责人必须为在职启用的内部用户");
        }
        SysDept dept = new SysDept();
        dept.setTenantId(tenantId);
        dept.setParentId(parentId);
        dept.setOrgCategory(normalizedCategory);
        dept.setOrgType(normalizedType);
        dept.setName(req.name().trim());
        dept.setLeaderUserId(ORG_CATEGORY_INTERNAL.equals(normalizedCategory) ? req.leaderUserId() : null);
        dept.setExternalContactName(ORG_CATEGORY_EXTERNAL.equals(normalizedCategory) ? trimToNull(req.externalContactName()) : null);
        dept.setExternalContactPhone(ORG_CATEGORY_EXTERNAL.equals(normalizedCategory) ? trimToNull(req.externalContactPhone()) : null);
        dept.setCreditCode(ORG_CATEGORY_EXTERNAL.equals(normalizedCategory) ? trimToNull(req.creditCode()) : null);
        dept.setQualificationLevel(ORG_CATEGORY_EXTERNAL.equals(normalizedCategory) ? trimToNull(req.qualificationLevel()) : null);
        dept.setSort(req.sort() == null ? 0 : req.sort());
        dept.setEnabled(req.enabled());
        dept.setDeleted(0);
        deptService.save(dept);
        return ok(Map.of("id", dept.getId()));
    }

    @PutMapping("/depts/{id}")
    @RequirePermission(value = {"dept:update"}, message = "无权编辑部门")
    @AuditOperation(module = "dept", action = "update", name = "编辑部门", bizType = "DEPT", permission = "dept:update")
    public Map<String, Object> updateDept(@PathVariable Long id, @Valid @RequestBody DeptReq req) {
        SysDept dept = deptService.getById(id);
        if (dept == null || !Objects.equals(dept.getTenantId(), currentTenantId())) {
            return fail("部门不存在");
        }
        Long parentId = req.parentId() == null ? 0L : req.parentId();
        if (Objects.equals(parentId, id)) {
            return fail("上级组织不能是自己");
        }
        SysDept parentDept = null;
        if (parentId > 0) {
            parentDept = deptService.getById(parentId);
            if (parentDept == null || !Objects.equals(parentDept.getTenantId(), dept.getTenantId())) {
                return fail("上级组织不存在");
            }
        }
        if (isDescendantDept(dept.getTenantId(), parentId, id)) {
            return fail("上级组织不能选择下级组织");
        }
        String normalizedCategory = normalizeOrgCategory(req.orgCategory());
        String normalizedType = normalizeOrgType(req.orgType());
        String ruleError = validateDeptRule(dept, normalizedCategory, normalizedType, parentDept);
        if (ruleError != null) {
            return fail(ruleError);
        }
        if (!deptLeaderValid(dept.getTenantId(), req.leaderUserId(), normalizedCategory)) {
            return fail("内部组织负责人必须为在职启用的内部用户");
        }
        dept.setParentId(parentId);
        dept.setOrgCategory(normalizedCategory);
        dept.setOrgType(normalizedType);
        dept.setName(req.name().trim());
        dept.setLeaderUserId(ORG_CATEGORY_INTERNAL.equals(normalizedCategory) ? req.leaderUserId() : null);
        dept.setExternalContactName(ORG_CATEGORY_EXTERNAL.equals(normalizedCategory) ? trimToNull(req.externalContactName()) : null);
        dept.setExternalContactPhone(ORG_CATEGORY_EXTERNAL.equals(normalizedCategory) ? trimToNull(req.externalContactPhone()) : null);
        dept.setCreditCode(ORG_CATEGORY_EXTERNAL.equals(normalizedCategory) ? trimToNull(req.creditCode()) : null);
        dept.setQualificationLevel(ORG_CATEGORY_EXTERNAL.equals(normalizedCategory) ? trimToNull(req.qualificationLevel()) : null);
        dept.setSort(req.sort() == null ? 0 : req.sort());
        dept.setEnabled(req.enabled());
        deptService.updateById(dept);
        return ok(Map.of());
    }

    @PutMapping("/depts/{id}/status")
    @RequirePermission(value = {"dept:status"}, message = "无权变更部门状态")
    @AuditOperation(module = "dept", action = "status", name = "变更部门状态", bizType = "DEPT", permission = "dept:status")
    public Map<String, Object> deptStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        SysDept dept = deptService.getById(id);
        if (dept == null || !Objects.equals(dept.getTenantId(), currentTenantId())) {
            return fail("部门不存在");
        }
        dept.setEnabled(req.enabled());
        deptService.updateById(dept);
        return ok(Map.of());
    }

    @DeleteMapping("/depts/{id}")
    @RequirePermission(value = {"dept:delete"}, message = "无权删除部门")
    @AuditOperation(module = "dept", action = "delete", name = "删除部门", bizType = "DEPT", permission = "dept:delete")
    public Map<String, Object> deleteDept(@PathVariable Long id) {
        SysDept dept = deptService.getById(id);
        if (dept == null || !Objects.equals(dept.getTenantId(), currentTenantId())) {
            return fail("组织不存在");
        }
        if (deptService.count(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, dept.getTenantId())
                .eq(SysDept::getParentId, id)) > 0) {
            return fail("请先删除下级组织");
        }
        if (userService.count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, dept.getTenantId())
                .eq(SysUser::getDeptId, id)) > 0) {
            return fail("组织下仍存在用户，无法删除");
        }
        roleDeptService.remove(new LambdaQueryWrapper<SysRoleDept>().eq(SysRoleDept::getDeptId, id));
        deptService.removeById(id);
        return ok(Map.of());
    }

    @GetMapping("/menus/tree")
    public Map<String, Object> menuTree() {
        List<SysMenu> menus = menuService.list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        return ok(Map.of("list", buildMenuTree(menus)));
    }

    @GetMapping("/menus/sidebar")
    public Map<String, Object> sidebarMenuTree() {
        Set<Long> visibleMenuIds = accessControlService.currentSidebarMenuIds();
        if (visibleMenuIds.isEmpty()) {
            return ok(Map.of("list", List.of()));
        }
        List<SysMenu> menus = menuService.list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .eq(SysMenu::getEnabled, true)
                .in(SysMenu::getId, visibleMenuIds)
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        return ok(Map.of("list", buildMenuTree(menus)));
    }

    @GetMapping("/menus")
    @RequirePermission(value = {"menu:manage"}, message = "无权查看菜单数据")
    public Map<String, Object> menuList() {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理菜单");
        }
        List<SysMenu> menus = menuService.list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        return ok(Map.of(
                "list", buildMenuTree(menus),
                "parentOptions", buildMenuParentOptions(menus),
                "typeOptions", List.of(
                        Map.of("value", 1, "label", "菜单"),
                        Map.of("value", 2, "label", "按钮")
                )
        ));
    }

    @PostMapping("/menus")
    @RequirePermission(value = {"menu:create"}, message = "无权新增菜单")
    @AuditOperation(module = "menu", action = "create", name = "新增菜单", bizType = "MENU", permission = "menu:create")
    public Map<String, Object> createMenu(@Valid @RequestBody MenuReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理菜单");
        }
        String validationError = validateMenuReq(null, req);
        if (validationError != null) {
            return fail(validationError);
        }
        SysMenu menu = new SysMenu();
        menu.setTenantId(AccessControlService.DEFAULT_PLATFORM_TENANT_ID);
        applyMenuReq(menu, req);
        menu.setDeleted(0);
        if (!menuService.save(menu)) {
            return fail("菜单保存失败");
        }
        return ok(Map.of("id", menu.getId()));
    }

    @PutMapping("/menus/{id}")
    @RequirePermission(value = {"menu:update"}, message = "无权编辑菜单")
    @AuditOperation(module = "menu", action = "update", name = "编辑菜单", bizType = "MENU", permission = "menu:update")
    public Map<String, Object> updateMenu(@PathVariable Long id, @Valid @RequestBody MenuReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理菜单");
        }
        SysMenu menu = menuService.getById(id);
        if (menu == null || !Objects.equals(menu.getTenantId(), AccessControlService.DEFAULT_PLATFORM_TENANT_ID)) {
            return fail("菜单不存在");
        }
        String validationError = validateMenuReq(menu, req);
        if (validationError != null) {
            return fail(validationError);
        }
        applyMenuReq(menu, req);
        if (!menuService.updateById(menu)) {
            return fail("菜单保存失败");
        }
        return ok(Map.of());
    }

    @PutMapping("/menus/{id}/status")
    @RequirePermission(value = {"menu:status"}, message = "无权变更菜单状态")
    @AuditOperation(module = "menu", action = "status", name = "变更菜单状态", bizType = "MENU", permission = "menu:status")
    public Map<String, Object> menuStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理菜单");
        }
        SysMenu menu = menuService.getById(id);
        if (menu == null || !Objects.equals(menu.getTenantId(), AccessControlService.DEFAULT_PLATFORM_TENANT_ID)) {
            return fail("菜单不存在");
        }
        menu.setEnabled(req.enabled());
        if (!menuService.updateById(menu)) {
            return fail("菜单状态保存失败");
        }
        return ok(Map.of());
    }

    @PutMapping("/menus/{id}/sort")
    @Transactional
    @RequirePermission(value = {"menu:sort"}, message = "无权调整菜单排序")
    @AuditOperation(module = "menu", action = "sort", name = "调整菜单排序", bizType = "MENU", permission = "menu:sort")
    public Map<String, Object> menuSort(@PathVariable Long id, @Valid @RequestBody MenuSortReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理菜单");
        }
        SysMenu menu = menuService.getById(id);
        if (menu == null || !Objects.equals(menu.getTenantId(), AccessControlService.DEFAULT_PLATFORM_TENANT_ID)) {
            return fail("菜单不存在");
        }
        List<SysMenu> siblings = menuService.list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .eq(SysMenu::getParentId, Optional.ofNullable(menu.getParentId()).orElse(0L))
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        int currentIndex = -1;
        for (int index = 0; index < siblings.size(); index++) {
            if (Objects.equals(siblings.get(index).getId(), id)) {
                currentIndex = index;
                break;
            }
        }
        if (currentIndex < 0) {
            return fail("菜单不存在");
        }
        int targetIndex = "UP".equalsIgnoreCase(req.direction()) ? currentIndex - 1 : currentIndex + 1;
        if (targetIndex < 0 || targetIndex >= siblings.size()) {
            return fail("已处于当前位置，无法继续移动");
        }
        SysMenu current = siblings.remove(currentIndex);
        siblings.add(targetIndex, current);
        for (int index = 0; index < siblings.size(); index++) {
            SysMenu item = siblings.get(index);
            item.setSort((index + 1) * 10);
            if (!menuService.updateById(item)) {
                return fail("菜单排序保存失败");
            }
        }
        return ok(Map.of());
    }

    @DeleteMapping("/menus/{id}")
    @Transactional
    @RequirePermission(value = {"menu:delete"}, message = "无权删除菜单")
    @AuditOperation(module = "menu", action = "delete", name = "删除菜单", bizType = "MENU", permission = "menu:delete")
    public Map<String, Object> deleteMenu(@PathVariable Long id) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可管理菜单");
        }
        SysMenu menu = menuService.getById(id);
        if (menu == null || !Objects.equals(menu.getTenantId(), AccessControlService.DEFAULT_PLATFORM_TENANT_ID)) {
            return fail("菜单不存在");
        }
        if (menuService.count(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id)) > 0) {
            return fail("请先删除下级菜单");
        }
        roleMenuService.remove(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, id));
        menuService.removeById(id);
        return ok(Map.of());
    }

    @GetMapping("/roles")
    @RequirePermission(value = {"role:manage"}, message = "无权查看角色数据")
    public Map<String, Object> roleList() {
        Long tenantId = currentTenantId();
        if (!ensureTenantAccessible(tenantId)) {
            return fail("当前租户不可访问");
        }
        tenantDefaultRoleService.ensureDefaultRoles(tenantId);
        List<SysRole> roles = roleService.list(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getTenantId, tenantId)
                .orderByAsc(SysRole::getId));
        Map<Long, List<Long>> roleMenus = roleMenuService.list(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getTenantId, tenantId))
                .stream()
                .collect(Collectors.groupingBy(SysRoleMenu::getRoleId, Collectors.mapping(SysRoleMenu::getMenuId, Collectors.toList())));
        Map<Long, List<Long>> roleDepts = roleDeptService.list(new LambdaQueryWrapper<SysRoleDept>().eq(SysRoleDept::getTenantId, tenantId))
                .stream()
                .collect(Collectors.groupingBy(SysRoleDept::getRoleId, Collectors.mapping(SysRoleDept::getDeptId, Collectors.toList())));
        Map<Long, List<Map<String, Object>>> roleFieldPermissions = roleFieldPermissionService.list(new LambdaQueryWrapper<SysRoleFieldPermission>()
                        .eq(SysRoleFieldPermission::getTenantId, tenantId))
                .stream()
                .collect(Collectors.groupingBy(SysRoleFieldPermission::getRoleId,
                        Collectors.mapping(item -> Map.<String, Object>of(
                                "moduleCode", safe(item.getModuleCode()),
                                "fieldKey", safe(item.getFieldKey()),
                                "visible", Boolean.TRUE.equals(item.getVisible()),
                                "editable", Boolean.TRUE.equals(item.getEditable())
                        ), Collectors.toList())));
        List<Map<String, Object>> list = roles.stream().map(role -> Map.<String, Object>of(
                "id", role.getId(),
                "code", role.getCode(),
                "name", role.getName(),
                "accessLevel", displayRoleAccessLevel(role),
                "dataScope", role.getDataScope(),
                "fixed", tenantDefaultRoleService.isProtectedRole(role),
                "enabled", Boolean.TRUE.equals(role.getEnabled()),
                "menuIds", roleMenus.getOrDefault(role.getId(), List.of()),
                "deptIds", roleDepts.getOrDefault(role.getId(), List.of()),
                "fieldPermissions", roleFieldPermissions.getOrDefault(role.getId(), defaultRoleFieldPermissions())
        )).toList();
        return ok(Map.of(
                "list", list,
                "fieldModules", fieldPermissionMetadataService.moduleMaps(),
                "dataScopeOptions", accessControlService.supportedDataScopes(),
                "accessLevelOptions", supportedRoleAccessLevels()
        ));
    }

    @GetMapping("/roles/{id}/members")
    @RequirePermission(value = {"role:member:view", "role:manage"}, any = true, message = "无权查看角色成员")
    public Map<String, Object> roleMembers(@PathVariable Long id) {
        Long tenantId = currentTenantId();
        SysRole role = roleService.getById(id);
        if (role == null || !Objects.equals(role.getTenantId(), tenantId)) {
            return fail("角色不存在");
        }

        Set<Long> visibleUserIds = accessControlService.visibleUserIds(tenantId);
        List<SysUserRole> relations = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getTenantId, tenantId)
                        .eq(SysUserRole::getRoleId, id))
                .stream()
                .filter(item -> visibleUserIds.contains(item.getUserId()))
                .sorted(Comparator.comparing(SysUserRole::getCreateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(SysUserRole::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        if (relations.isEmpty()) {
            return ok(Map.of(
                    "role", Map.of("id", role.getId(), "name", role.getName(), "code", role.getCode()),
                    "list", List.of(),
                    "total", 0
            ));
        }

        List<Long> userIds = relations.stream().map(SysUserRole::getUserId).distinct().toList();
        Map<Long, SysUser> userMap = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, item -> item));
        List<Long> deptIds = userMap.values().stream()
                .map(SysUser::getDeptId)
                .filter(deptId -> deptId != null && deptId > 0)
                .distinct()
                .toList();
        Map<Long, String> deptMap = deptIds.isEmpty() ? Map.of() : deptService.listByIds(deptIds).stream()
                .collect(Collectors.toMap(SysDept::getId, SysDept::getName));

        List<Map<String, Object>> list = relations.stream()
                .map(relation -> {
                    SysUser user = userMap.get(relation.getUserId());
                    if (user == null) {
                        return null;
                    }
                    return Map.<String, Object>of(
                            "relationId", relation.getId(),
                            "userId", user.getId(),
                            "username", safe(user.getUsername()),
                            "realName", safe(user.getRealName()),
                            "deptName", user.getDeptId() == null || user.getDeptId() <= 0
                                    ? tenantDirectLabel(user.getTenantId())
                                    : deptMap.getOrDefault(user.getDeptId(), "-"),
                            "mobile", safe(user.getMobile()),
                            "email", safe(user.getEmail()),
                            "addTime", relation.getCreateTime() == null ? "" : relation.getCreateTime().toString().replace("T", " "),
                            "addBy", safe(relation.getCreateByName())
                    );
                })
                .filter(Objects::nonNull)
                .toList();

        return ok(Map.of(
                "role", Map.of("id", role.getId(), "name", role.getName(), "code", role.getCode()),
                "list", list,
                "total", list.size()
        ));
    }

    @PostMapping("/roles")
    @Transactional
    @RequirePermission(value = {"role:create"}, message = "无权新增角色")
    @AuditOperation(module = "role", action = "create", name = "新增角色", bizType = "ROLE", permission = "role:create")
    public Map<String, Object> createRole(@Valid @RequestBody RoleReq req) {
        Long tenantId = currentTenantId();
        if (!ensureTenantAccessible(tenantId)) {
            return fail("当前租户不可操作");
        }
        String accessLevelMessage = accessControlService.validateRoleAccessLevel(tenantId, req.accessLevel());
        if (accessLevelMessage != null) {
            return fail(accessLevelMessage);
        }
        String quotaMessage = accessControlService.quotaExceededMessage(
                tenantId,
                "ROLE",
                roleService.count(new LambdaQueryWrapper<SysRole>().eq(SysRole::getTenantId, tenantId)) + 1
        );
        if (quotaMessage != null) {
            return fail(quotaMessage);
        }
        if (!menuIdsExist(req.menuIds())) {
            return fail("菜单权限包含无效菜单");
        }
        if (!validRoleDataScope(req.dataScope())) {
            return fail("数据权限级别无效");
        }
        if ("CUSTOM".equalsIgnoreCase(req.dataScope()) && !deptIdsExistInTenant(tenantId, req.deptIds())) {
            return fail("自定义部门范围包含无效部门");
        }
        String fieldPermissionError = validateFieldPermissions(req.fieldPermissions());
        if (fieldPermissionError != null) {
            return fail(fieldPermissionError);
        }
        if (tenantDefaultRoleService.isProtectedRoleCode(req.code())) {
            return fail("系统默认角色编码不可手动创建");
        }
        if (roleService.count(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getTenantId, tenantId)
                .eq(SysRole::getCode, req.code().trim())) > 0) {
            return fail("角色编码已存在");
        }
        SysRole role = new SysRole();
        role.setTenantId(tenantId);
        role.setCode(req.code().trim());
        role.setName(req.name().trim());
        role.setRoleCode(tenantId + "_" + req.code().trim());
        role.setRoleName(req.name().trim());
        role.setAccessLevel(accessControlService.normalizeAccessLevel(req.accessLevel()));
        role.setDataScope(req.dataScope().trim());
        role.setEnabled(req.enabled());
        role.setDeleted(0);
        roleService.save(role);
        saveRoleRelations(
                tenantId,
                role.getId(),
                req.menuIds(),
                "CUSTOM".equalsIgnoreCase(req.dataScope()) ? req.deptIds() : List.of(),
                normalizeFieldPermissions(req.fieldPermissions())
        );
        return ok(Map.of("id", role.getId()));
    }

    @PutMapping("/roles/{id}")
    @Transactional
    @RequirePermission(value = {"role:update"}, message = "无权编辑角色")
    @AuditOperation(module = "role", action = "update", name = "编辑角色", bizType = "ROLE", permission = "role:update")
    public Map<String, Object> updateRole(@PathVariable Long id, @Valid @RequestBody RoleReq req) {
        Long tenantId = currentTenantId();
        SysRole role = roleService.getById(id);
        if (role == null || !Objects.equals(role.getTenantId(), tenantId)) {
            return fail("角色不存在");
        }
        if (tenantDefaultRoleService.isProtectedRole(role)) {
            return fail("系统默认角色不允许手动编辑");
        }
        String accessLevelMessage = accessControlService.validateRoleAccessLevel(tenantId, req.accessLevel());
        if (accessLevelMessage != null) {
            return fail(accessLevelMessage);
        }
        if (!menuIdsExist(req.menuIds())) {
            return fail("菜单权限包含无效菜单");
        }
        if (!validRoleDataScope(req.dataScope())) {
            return fail("数据权限级别无效");
        }
        if ("CUSTOM".equalsIgnoreCase(req.dataScope()) && !deptIdsExistInTenant(tenantId, req.deptIds())) {
            return fail("自定义部门范围包含无效部门");
        }
        String fieldPermissionError = validateFieldPermissions(req.fieldPermissions());
        if (fieldPermissionError != null) {
            return fail(fieldPermissionError);
        }
        if (tenantDefaultRoleService.isProtectedRoleCode(req.code())) {
            return fail("系统默认角色编码不可占用");
        }
        if (roleService.count(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getTenantId, tenantId)
                .eq(SysRole::getCode, req.code().trim())
                .ne(SysRole::getId, id)) > 0) {
            return fail("角色编码已存在");
        }
        role.setCode(req.code().trim());
        role.setName(req.name().trim());
        role.setRoleCode(tenantId + "_" + req.code().trim());
        role.setRoleName(req.name().trim());
        role.setAccessLevel(accessControlService.normalizeAccessLevel(req.accessLevel()));
        role.setDataScope(req.dataScope().trim());
        role.setEnabled(req.enabled());
        roleService.updateById(role);
        saveRoleRelations(
                tenantId,
                id,
                req.menuIds(),
                "CUSTOM".equalsIgnoreCase(req.dataScope()) ? req.deptIds() : List.of(),
                normalizeFieldPermissions(req.fieldPermissions())
        );
        return ok(Map.of());
    }

    @PutMapping("/roles/{id}/status")
    @RequirePermission(value = {"role:status"}, message = "无权变更角色状态")
    @AuditOperation(module = "role", action = "status", name = "变更角色状态", bizType = "ROLE", permission = "role:status")
    public Map<String, Object> roleStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        SysRole role = roleService.getById(id);
        if (role == null || !Objects.equals(role.getTenantId(), currentTenantId())) {
            return fail("角色不存在");
        }
        if (tenantDefaultRoleService.isProtectedRole(role)) {
            return fail("系统默认角色不允许停用");
        }
        role.setEnabled(req.enabled());
        roleService.updateById(role);
        return ok(Map.of());
    }

    @DeleteMapping("/roles/{id}")
    @Transactional
    @RequirePermission(value = {"role:delete"}, message = "无权删除角色")
    @AuditOperation(module = "role", action = "delete", name = "删除角色", bizType = "ROLE", permission = "role:delete")
    public Map<String, Object> deleteRole(@PathVariable Long id) {
        SysRole role = roleService.getById(id);
        if (role == null || !Objects.equals(role.getTenantId(), currentTenantId())) {
            return fail("角色不存在");
        }
        if (tenantDefaultRoleService.isProtectedRole(role)) {
            return fail("系统默认角色不可删除");
        }
        if (userRoleService.count(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id)) > 0) {
            return fail("角色已分配给用户，无法删除");
        }
        roleMenuService.remove(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        roleDeptService.remove(new LambdaQueryWrapper<SysRoleDept>().eq(SysRoleDept::getRoleId, id));
        roleFieldPermissionService.remove(new LambdaQueryWrapper<SysRoleFieldPermission>().eq(SysRoleFieldPermission::getRoleId, id));
        roleService.removeById(id);
        return ok(Map.of());
    }

    @GetMapping("/users")
    @RequirePermission(value = {"user:manage"}, message = "无权查看用户数据")
    @FieldPermissionResponse({"user"})
    public Map<String, Object> userList(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) Long tenantId
    ) {
        Long currentTenantId = currentTenantId();
        Long queryTenantId = tenantId == null ? currentTenantId : internalTenantIdOrNull(tenantId);
        if (tenantId != null && queryTenantId == null) {
            return fail("目标租户不存在");
        }
        if (queryTenantId != null && !ensureTenantAccessible(queryTenantId) && !Objects.equals(queryTenantId, currentTenantId)) {
            return fail("无权查看该租户用户");
        }
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(currentTenantId);
        if (!dataScope.tenantAllowed()) {
            return ok(Map.of("list", List.of(), "total", 0));
        }

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>();
        if (queryTenantId != null) {
            wrapper.eq(SysUser::getTenantId, queryTenantId);
        }
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword.trim())
                    .or().like(SysUser::getRealName, keyword.trim())
                    .or().like(SysUser::getMobile, keyword.trim()));
        }
        if (username != null && !username.isBlank()) {
            wrapper.eq(SysUser::getUsername, username.trim());
        }

        if (dataScope.selfOnly()) {
            wrapper.eq(SysUser::getId, dataScope.userId());
        } else if (!dataScope.tenantWide()) {
            if (dataScope.deptIds().isEmpty()) {
                wrapper.eq(SysUser::getId, dataScope.userId());
            } else {
                wrapper.and(w -> w.in(SysUser::getDeptId, dataScope.deptIds()).or().eq(SysUser::getId, dataScope.userId()));
            }
        }
        wrapper.orderByDesc(SysUser::getId);
        IPage<SysUser> result = userService.page(new Page<>(page, pageSize), wrapper);

        List<Long> deptIds = result.getRecords().stream()
                .map(SysUser::getDeptId)
                .filter(deptId -> deptId != null && deptId > 0)
                .distinct()
                .toList();
        Map<Long, String> deptMap = deptIds.isEmpty() ? Map.of() : deptService.listByIds(deptIds).stream()
                .collect(Collectors.toMap(SysDept::getId, SysDept::getName));
        Map<Long, String> tenantMap = result.getRecords().isEmpty() ? Map.of() : tenantService.listByIds(
                        result.getRecords().stream().map(SysUser::getTenantId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(SysTenant::getId, SysTenant::getName));

        List<Long> userIds = result.getRecords().stream().map(SysUser::getId).toList();
        Map<Long, List<Long>> userRoleIds = userIds.isEmpty() ? Map.of() : userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                        .in(SysUserRole::getUserId, userIds))
                .stream()
                .collect(Collectors.groupingBy(SysUserRole::getUserId, Collectors.mapping(SysUserRole::getRoleId, Collectors.toList())));
        List<Long> roleIds = userRoleIds.values().stream().flatMap(Collection::stream).distinct().toList();
        Map<Long, String> roleMap = roleIds.isEmpty() ? Map.of() : roleService.listByIds(roleIds).stream()
                .collect(Collectors.toMap(SysRole::getId, SysRole::getName));
        Map<Long, Set<String>> menuPathsByUser = accessControlService.menuPathMapByUserIds(userIds);

        List<Map<String, Object>> list = result.getRecords().stream().map(user -> {
            List<Long> currentRoleIds = userRoleIds.getOrDefault(user.getId(), List.of());
            List<String> roleNames = currentRoleIds.stream()
                    .map(roleMap::get)
                    .filter(Objects::nonNull)
                    .toList();
            Long externalTenantId = tenantIdentityService.toExternalTenantId(user.getTenantId());
            boolean dirtyTenant = user.getTenantId() == null || user.getTenantId() <= 0;
            boolean dirtyMobile = user.getMobile() == null || user.getMobile().isBlank();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("tenantId", externalTenantId);
            row.put("tenantName", isPlatformAdminUser(user)
                    ? "Yara平台顶级租户（直属）"
                    : (dirtyTenant ? "未归属（脏数据）" : tenantMap.getOrDefault(user.getTenantId(), "未归属（脏数据）")));
            row.put("tenantDirty", dirtyTenant);
            row.put("deptId", user.getDeptId() == null || user.getDeptId() <= 0 ? 0L : user.getDeptId());
            row.put("deptName", user.getDeptId() == null || user.getDeptId() <= 0
                    ? tenantDirectLabel(user.getTenantId())
                    : deptMap.getOrDefault(user.getDeptId(), "-"));
            row.put("username", user.getUsername());
            row.put("realName", safe(user.getRealName()));
            row.put("mobile", safe(user.getMobile()));
            row.put("email", safe(user.getEmail()));
            row.put("enabled", Boolean.TRUE.equals(user.getEnabled()));
            row.put("archived", Boolean.TRUE.equals(user.getArchived()));
            row.put("archiveReason", safe(user.getArchiveReason()));
            row.put("archivedAt", user.getArchivedAt());
            row.put("dirtyMobile", dirtyMobile);
            row.put("roleIds", currentRoleIds);
            row.put("roleNames", roleNames);
            row.put("menuPaths", menuPathsByUser.getOrDefault(user.getId(), Set.of()));
            return row;
        }).toList();

        return ok(Map.of("list", list, "total", result.getTotal()));
    }

    @PostMapping("/users")
    @Transactional
    @RequirePermission(value = {"user:create"}, message = "无权新增用户")
    @FieldPermissionCheck({"user"})
    @AuditOperation(module = "user", action = "create", name = "新增用户", bizType = "USER", permission = "user:create")
    public Map<String, Object> createUser(@Valid @RequestBody UserReq req) {
        Long tenantId = resolveOperableInternalTenantId(req.tenantId());
        if (tenantId == null) {
            return fail("目标租户不存在");
        }
        if (!ensureTenantOperable(tenantId)) {
            return fail("当前租户不可操作");
        }
        if (!tenantEnabled(tenantId)) {
            return fail("租户已停用，无法新增用户");
        }
        Long normalizedDeptId = normalizeDeptId(req.deptId());
        List<Long> targetRoleIds = normalizeCreateUserRoleIds(tenantId, req.roleIds());
        if (!deptIdValid(tenantId, normalizedDeptId)) {
            return fail("所属部门不存在");
        }
        if (!roleIdsExistInTenant(tenantId, targetRoleIds)) {
            return fail("角色分配包含无效角色");
        }
        String assignmentMessage = accessControlService.validateRoleAssignment(tenantId, targetRoleIds);
        if (assignmentMessage != null) {
            return fail(assignmentMessage);
        }
        String quotaMessage = accessControlService.quotaExceededMessage(
                tenantId,
                "USER",
                userService.count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getTenantId, tenantId)) + 1
        );
        if (quotaMessage != null) {
            return fail(quotaMessage);
        }
        String username = req.username().trim();
        String mobile = req.mobile().trim();
        String email = trimToNull(req.email());
        String uniqueMessage = validateUserUniqueness(tenantId, username, mobile, email, null);
        if (uniqueMessage != null) {
            return fail(uniqueMessage);
        }
        String accountMessage = validateUserAccountRules(tenantId, username, mobile, email, req.enabled(), true);
        if (accountMessage != null) {
            return fail(accountMessage);
        }
        SysUser user = new SysUser();
        applyUserReq(user, tenantId, req);
        user.setPassword(req.password() == null || req.password().isBlank() ? "123456" : req.password().trim());
        user.setLoginEnabled(true);
        user.setDeleted(0);
        user.setArchived(0);
        userService.save(user);
        if (user.getMobileOwnerUserId() == null) {
            user.setMobileOwnerUserId(user.getId());
            userService.updateById(user);
        }
        ensureUserTenantBinding(user.getId(), tenantId, "PERMANENT");
        saveUserRoles(tenantId, user.getId(), targetRoleIds);
        return ok(Map.of("id", user.getId()));
    }

    @PutMapping("/users/{id}")
    @Transactional
    @RequirePermission(value = {"user:update"}, message = "无权编辑用户")
    @FieldPermissionCheck(value = {"user"}, idParam = "id")
    @AuditOperation(module = "user", action = "update", name = "编辑用户", bizType = "USER", permission = "user:update")
    public Map<String, Object> updateUser(@PathVariable Long id, @Valid @RequestBody UserReq req) {
        SysUser user = userService.getById(id);
        if (user == null) {
            return fail("用户不存在");
        }
        if (!ensureTenantOperable(user.getTenantId())) {
            return fail("用户不存在");
        }
        Long tenantId = req.tenantId() == null ? user.getTenantId() : internalTenantIdOrNull(req.tenantId());
        if (tenantId == null) {
            return fail("目标租户不存在");
        }
        if (!ensureTenantOperable(tenantId)) {
            return fail("当前租户不可操作");
        }
        Long normalizedDeptId = normalizeDeptId(req.deptId());
        List<Long> targetRoleIds = normalizeUpdateUserRoleIds(tenantId, id, req.roleIds());
        if (!deptIdValid(tenantId, normalizedDeptId)) {
            return fail("所属部门不存在");
        }
        if (!roleIdsExistInTenant(tenantId, targetRoleIds)) {
            return fail("角色分配包含无效角色");
        }
        String assignmentMessage = accessControlService.validateRoleAssignment(tenantId, targetRoleIds);
        if (assignmentMessage != null) {
            return fail(assignmentMessage);
        }
        String username = req.username().trim();
        String mobile = req.mobile().trim();
        String email = trimToNull(req.email());
        String uniqueMessage = validateUserUniqueness(tenantId, username, mobile, email, id);
        if (uniqueMessage != null) {
            return fail(uniqueMessage);
        }
        String accountMessage = validateUserAccountRules(tenantId, username, mobile, email, req.enabled(), false);
        if (accountMessage != null) {
            return fail(accountMessage);
        }
        applyUserReq(user, tenantId, req);
        if (user.getMobileOwnerUserId() == null) {
            user.setMobileOwnerUserId(user.getId());
        }
        if (user.getLoginEnabled() == null) {
            user.setLoginEnabled(true);
        }
        if (Boolean.FALSE.equals(req.enabled())) {
            user.setLoginEnabled(false);
        }
        if (req.password() != null && !req.password().isBlank()) {
            user.setPassword(req.password().trim());
        }
        userService.updateById(user);
        ensureUserTenantBinding(user.getId(), tenantId, "PERMANENT");
        saveUserRoles(tenantId, id, targetRoleIds);
        return ok(Map.of());
    }

    @DeleteMapping("/users/{id}")
    @Transactional
    @RequirePermission(value = {"user:delete"}, message = "无权删除用户")
    @AuditOperation(module = "user", action = "archive", name = "归档用户", bizType = "USER", permission = "user:delete")
    public Map<String, Object> deleteUser(@PathVariable Long id) {
        SysUser user = userService.getById(id);
        if (user == null || !ensureTenantOperable(user.getTenantId())) {
            return fail("用户不存在");
        }
        user.setEnabled(false);
        user.setLoginEnabled(false);
        user.setArchived(1);
        user.setArchiveReason("历史脏数据，已归档");
        user.setArchivedAt(LocalDateTime.now());
        userService.updateById(user);
        return ok(Map.of());
    }

    @PutMapping("/users/{id}/status")
    @RequirePermission(value = {"user:status"}, message = "无权变更用户状态")
    @AuditOperation(module = "user", action = "status", name = "变更用户状态", bizType = "USER", permission = "user:status")
    public Map<String, Object> changeUserStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        SysUser user = userService.getById(id);
        if (user == null || !ensureTenantOperable(user.getTenantId())) {
            return fail("用户不存在");
        }
        if (Boolean.TRUE.equals(req.enabled()) && Boolean.TRUE.equals(user.getArchived())) {
            return fail("已归档账号不可启用");
        }
        user.setEnabled(req.enabled());
        if (Boolean.FALSE.equals(req.enabled())) {
            user.setLoginEnabled(false);
        }
        userService.updateById(user);
        return ok(Map.of());
    }

    @PutMapping("/users/{id}/reset-password")
    @RequirePermission(value = {"user:reset-password"}, message = "无权重置用户密码")
    @AuditOperation(module = "user", action = "reset-password", name = "重置用户密码", bizType = "USER", permission = "user:reset-password")
    public Map<String, Object> resetPassword(@PathVariable Long id) {
        SysUser user = userService.getById(id);
        if (user == null || !ensureTenantOperable(user.getTenantId())) {
            return fail("用户不存在");
        }
        user.setPassword("123456");
        userService.updateById(user);
        return ok(Map.of("defaultPassword", "123456"));
    }

    @GetMapping("/lookup")
    @RequirePermission(value = {"user:manage"}, message = "无权查看用户管理基础数据")
    public Map<String, Object> lookup() {
        Long tenantId = currentTenantId();
        tenantDefaultRoleService.ensureDefaultRoles(tenantId);
        AccessControlService.DataScope dataScope = accessControlService.resolveDataScope(tenantId);
        if (!dataScope.tenantAllowed()) {
            return ok(Map.of(
                    "tenants", operableTenantMapsForCurrentContext(),
                    "depts", List.of(),
                    "roles", List.of(),
                    "defaultRoleIds", tenantDefaultRoleService.suggestedRoleIdsForNewUser(tenantId)
            ));
        }

        List<Map<String, Object>> tenants = operableTenantMapsForCurrentContext();
        List<SysDept> depts = deptService.list(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .orderByAsc(SysDept::getSort)
                .orderByAsc(SysDept::getId));
        if (!dataScope.tenantWide()) {
            Set<Long> visibleDeptIds = dataScope.selfOnly()
                    ? accessControlService.deptIdsWithAncestors(tenantId, dataScope.deptId() == null ? Set.of() : Set.of(dataScope.deptId()))
                    : accessControlService.deptIdsWithAncestors(tenantId, dataScope.deptIds());
            depts = depts.stream().filter(dept -> visibleDeptIds.contains(dept.getId())).toList();
        }

        List<Map<String, Object>> deptTrees = buildDeptTree(depts);
        List<Map<String, Object>> roles = roleService.list(new LambdaQueryWrapper<SysRole>()
                        .eq(SysRole::getTenantId, tenantId)
                        .orderByAsc(SysRole::getId))
                .stream().map(role -> Map.<String, Object>of(
                        "id", role.getId(),
                        "name", role.getName(),
                        "code", role.getCode(),
                        "dataScope", role.getDataScope(),
                        "enabled", Boolean.TRUE.equals(role.getEnabled())
                )).toList();
        return ok(Map.of(
                "tenants", tenants,
                "depts", deptTrees,
                "roles", roles,
                "defaultRoleIds", tenantDefaultRoleService.suggestedRoleIdsForNewUser(tenantId)
        ));
    }

    @GetMapping("/options")
    @RequirePermission(value = {"setting:view"}, message = "无权查看系统字典")
    public Map<String, Object> optionGroups(@RequestParam(required = false) String typeCodes) {
        List<String> codes = typeCodes == null || typeCodes.isBlank()
                ? List.of()
                : List.of(typeCodes.split(",")).stream().map(String::trim).filter(value -> !value.isBlank()).toList();
        return ok(Map.of("groups", buildOptionGroups(codes, true)));
    }

    @PutMapping("/options/{typeCode}")
    @Transactional
    @RequirePermission(value = {"setting:update"}, message = "无权维护系统字典")
    @AuditOperation(module = "setting", action = "save-option-group", name = "维护系统字典", bizType = "OPTION_GROUP", permission = "setting:update")
    public Map<String, Object> saveOptionGroup(@PathVariable String typeCode, @Valid @RequestBody OptionGroupReq req) {
        String normalizedTypeCode = typeCode == null ? "" : typeCode.trim();
        if (normalizedTypeCode.isBlank()) {
            return fail("字典类型不能为空");
        }
        if (!Objects.equals(normalizedTypeCode, req.typeCode().trim())) {
            return fail("路径类型与提交类型不一致");
        }
        if (req.items() == null || req.items().isEmpty()) {
            return fail("字典项不能为空");
        }
        if (PLATFORM_CONFIG_TYPE_CODE.equals(normalizedTypeCode) && !accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可维护平台参数");
        }
        Set<String> values = new LinkedHashSet<>();
        if (req.items().stream().map(item -> item.itemValue().trim()).anyMatch(itemValue -> !values.add(itemValue))) {
            return fail("字典值不能重复");
        }
        if (PLATFORM_CONFIG_TYPE_CODE.equals(normalizedTypeCode)) {
            boolean hasSystemName = req.items().stream().anyMatch(item -> SYSTEM_NAME_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasWelcomeTitle = req.items().stream().anyMatch(item -> WORKBENCH_WELCOME_TITLE_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasWelcomeDesc = req.items().stream().anyMatch(item -> WORKBENCH_WELCOME_DESC_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasIllustration = req.items().stream().anyMatch(item -> WORKBENCH_ILLUSTRATION_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginSlogan = req.items().stream().anyMatch(item -> LOGIN_PAGE_SLOGAN_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginDesc = req.items().stream().anyMatch(item -> LOGIN_PAGE_DESC_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginFormTitle = req.items().stream().anyMatch(item -> LOGIN_FORM_TITLE_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginTip = req.items().stream().anyMatch(item -> LOGIN_TIP_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginBtn = req.items().stream().anyMatch(item -> LOGIN_BTN_TEXT_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginSlideTip = req.items().stream().anyMatch(item -> LOGIN_SLIDE_TIP_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginTabSms = req.items().stream().anyMatch(item -> LOGIN_TAB_SMS_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginTabPassword = req.items().stream().anyMatch(item -> LOGIN_TAB_PASSWORD_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginTabRegister = req.items().stream().anyMatch(item -> LOGIN_TAB_REGISTER_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasWechatEntry = req.items().stream().anyMatch(item -> LOGIN_WECHAT_ENTRY_TEXT_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginMobilePlaceholder = req.items().stream().anyMatch(item -> LOGIN_MOBILE_PLACEHOLDER_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginAccountPlaceholder = req.items().stream().anyMatch(item -> LOGIN_ACCOUNT_PLACEHOLDER_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginPasswordPlaceholder = req.items().stream().anyMatch(item -> LOGIN_PASSWORD_PLACEHOLDER_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginCodePlaceholder = req.items().stream().anyMatch(item -> LOGIN_CODE_PLACEHOLDER_ITEM_VALUE.equals(item.itemValue().trim()));
            boolean hasLoginRegisterTip = req.items().stream().anyMatch(item -> LOGIN_REGISTER_TIP_ITEM_VALUE.equals(item.itemValue().trim()));
            if (!hasSystemName || !hasWelcomeTitle || !hasWelcomeDesc || !hasIllustration
                    || !hasLoginSlogan || !hasLoginDesc || !hasLoginFormTitle || !hasLoginTip || !hasLoginBtn
                    || !hasLoginSlideTip || !hasLoginTabSms || !hasLoginTabPassword || !hasLoginTabRegister
                    || !hasWechatEntry || !hasLoginMobilePlaceholder || !hasLoginAccountPlaceholder
                    || !hasLoginPasswordPlaceholder || !hasLoginCodePlaceholder || !hasLoginRegisterTip) {
                return fail("平台参数缺少登录页配置项");
            }
        }
        List<SysOption> items = req.items().stream().map(item -> {
            String itemValue = item.itemValue().trim();
            SysOption option = new SysOption();
            option.setItemValue(itemValue);
            option.setItemLabel(item.itemLabel().trim());
            option.setSort(item.sort() == null ? 0 : item.sort());
            option.setEnabled(item.enabled());
            option.setRemark(trimToNull(item.remark()));
            return option;
        }).toList();
        optionService.replaceGroup(normalizedTypeCode, req.typeName().trim(), items);
        return ok(Map.of());
    }

    @GetMapping("/audit/logs")
    @RequirePermission(value = {"setting:view"}, message = "无权查看操作审计日志")
    public Map<String, Object> auditLogs(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "20") long pageSize,
            @RequestParam(required = false) Long tenantId,
            @RequestParam(required = false) String moduleCode,
            @RequestParam(required = false) Boolean success
    ) {
        Long targetTenantId = accessControlService.isPlatformAdmin() && tenantId != null
                ? internalTenantIdOrNull(tenantId)
                : currentTenantId();
        if (targetTenantId == null) {
            return fail("目标租户不存在");
        }
        String normalizedModuleCode = trimToNull(moduleCode);
        LambdaQueryWrapper<SysOperationLog> wrapper = new LambdaQueryWrapper<SysOperationLog>()
                .eq(targetTenantId != null && targetTenantId > 0, SysOperationLog::getTenantId, targetTenantId)
                .eq(normalizedModuleCode != null, SysOperationLog::getModuleCode, normalizedModuleCode)
                .eq(success != null, SysOperationLog::getSuccess, success)
                .orderByDesc(SysOperationLog::getCreateTime)
                .orderByDesc(SysOperationLog::getId);

        IPage<SysOperationLog> result = accessControlService.isPlatformAdmin()
                ? TenantContext.callWithoutTenant(() -> operationLogService.page(new Page<>(page, pageSize), wrapper))
                : operationLogService.page(new Page<>(page, pageSize), wrapper);
        List<Map<String, Object>> list = result.getRecords().stream().<Map<String, Object>>map(item -> {
            LinkedHashMap<String, Object> row = new LinkedHashMap<>();
            row.put("id", item.getId());
            row.put("tenantId", tenantIdentityService.toExternalTenantId(item.getTenantId()));
            row.put("operatorId", item.getOperatorId() == null ? 0L : item.getOperatorId());
            row.put("operatorName", safe(item.getOperatorName()));
            row.put("moduleCode", safe(item.getModuleCode()));
            row.put("actionCode", safe(item.getActionCode()));
            row.put("actionName", safe(item.getActionName()));
            row.put("bizType", safe(item.getBizType()));
            row.put("bizId", safe(item.getBizId()));
            row.put("permissionKey", safe(item.getPermissionKey()));
            row.put("requestMethod", safe(item.getRequestMethod()));
            row.put("requestPath", safe(item.getRequestPath()));
            row.put("ipAddress", safe(item.getIpAddress()));
            row.put("success", Boolean.TRUE.equals(item.getSuccess()));
            row.put("detail", safe(item.getDetail()));
            row.put("createTime", item.getCreateTime());
            return row;
        }).toList();
        return ok(Map.of(
                "list", list,
                "total", result.getTotal(),
                "moduleOptions", List.of(
                        option("tenant", "租户管理"),
                        option("menu", "菜单管理"),
                        option("role", "角色管理"),
                        option("user", "用户管理"),
                        option("setting", "系统设置"),
                        option("workflow", "流程审批"),
                        option("project", "项目管理"),
                        option("auth", "认证登录")
                )
        ));
    }

    private void applyUserReq(SysUser user, Long tenantId, UserReq req) {
        user.setTenantId(tenantId);
        user.setDeptId(normalizeDeptId(req.deptId()));
        user.setUsername(req.username().trim());
        user.setRealName(req.realName().trim());
        user.setMobile(req.mobile().trim());
        user.setEmail(trimToNull(req.email()));
        user.setEnabled(req.enabled());
        if (Boolean.FALSE.equals(req.enabled())) {
            user.setLoginEnabled(false);
        }
    }

    private boolean isPlatformAdminUser(SysUser user) {
        return user != null
                && Objects.equals(user.getTenantId(), AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                && "superadmin".equalsIgnoreCase(safe(user.getUsername()));
    }

    private String validateUserUniqueness(Long tenantId, String username, String mobile, String email, Long currentUserId) {
        if (tenantId == null) {
            return "租户不能为空";
        }
        if (trimToNull(username) == null) {
            return "账号不能为空";
        }
        if (userService.count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getUsername, username)
                .eq(SysUser::getDeleted, 0)
                .ne(currentUserId != null, SysUser::getId, currentUserId)) > 0) {
            return "同一租户内账号已存在";
        }
        if (trimToNull(mobile) != null && userService.count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getMobile, mobile)
                .eq(SysUser::getDeleted, 0)
                .ne(currentUserId != null, SysUser::getId, currentUserId)) > 0) {
            return "同一租户内手机号已存在";
        }
        if (trimToNull(email) != null && userService.count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, tenantId)
                .eq(SysUser::getEmail, email)
                .eq(SysUser::getDeleted, 0)
                .ne(currentUserId != null, SysUser::getId, currentUserId)) > 0) {
            return "同一租户内邮箱已存在";
        }
        return null;
    }

    private String validateUserAccountRules(Long tenantId, String username, String mobile, String email, Boolean enabled, boolean isCreate) {
        if (tenantId == null) {
            return "租户不能为空";
        }
        if (trimToNull(mobile) == null) {
            return "手机号不能为空";
        }
        String normalizedUsername = username == null ? "" : username.trim().toLowerCase();
        if (!tenantId.equals(AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                && Set.of("superadmin", "admin", "root").contains(normalizedUsername)) {
            return "禁止使用通用敏感账号名";
        }
        if (tenantId.equals(AccessControlService.DEFAULT_PLATFORM_TENANT_ID)) {
            if (!"superadmin".equalsIgnoreCase(username) && !normalizedUsername.startsWith("sys_admin_")) {
                return "平台级管理员账号必须使用 superadmin 或 sys_admin_xxx 格式";
            }
            if (trimToNull(email) == null) {
                return "平台级管理员必须绑定企业邮箱";
            }
        }
        if (Boolean.TRUE.equals(enabled) && trimToNull(mobile) == null) {
            return "正式账号必须绑定手机号";
        }
        if (Boolean.FALSE.equals(enabled)) {
            return null;
        }
        return null;
    }

    private SysUser ensureTenantScopedUser(SysUser ownerUser, Long targetTenantId) {
        if (ownerUser == null || ownerUser.getId() == null || targetTenantId == null) {
            throw new IllegalStateException("当前用户不存在");
        }
        if (Objects.equals(ownerUser.getTenantId(), targetTenantId)) {
            if (ownerUser.getMobileOwnerUserId() == null) {
                ownerUser.setMobileOwnerUserId(ownerUser.getId());
            }
            if (ownerUser.getLoginEnabled() == null) {
                ownerUser.setLoginEnabled(true);
            }
            if (!Boolean.TRUE.equals(ownerUser.getEnabled())
                    || !Objects.equals(ownerUser.getMobileOwnerUserId(), ownerUser.getId())
                    || !Boolean.TRUE.equals(ownerUser.getLoginEnabled())) {
                ownerUser.setEnabled(true);
                ownerUser.setMobileOwnerUserId(ownerUser.getId());
                ownerUser.setLoginEnabled(true);
                userService.updateById(ownerUser);
            }
            return ownerUser;
        }

        SysUser tenantScopedUser = TenantContext.callWithoutTenant(() -> userService.getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getTenantId, targetTenantId)
                .eq(SysUser::getMobileOwnerUserId, ownerUser.getId())
                .last("limit 1")));
        if (tenantScopedUser != null) {
            boolean dirty = false;
            if (!Boolean.TRUE.equals(tenantScopedUser.getEnabled())) {
                tenantScopedUser.setEnabled(true);
                dirty = true;
            }
            if (!Objects.equals(tenantScopedUser.getMobileOwnerUserId(), ownerUser.getId())) {
                tenantScopedUser.setMobileOwnerUserId(ownerUser.getId());
                dirty = true;
            }
            if (!Boolean.FALSE.equals(tenantScopedUser.getLoginEnabled())) {
                tenantScopedUser.setLoginEnabled(false);
                dirty = true;
            }
            if (dirty) {
                userService.updateById(tenantScopedUser);
            }
            return tenantScopedUser;
        }

        SysUser created = new SysUser();
        created.setTenantId(targetTenantId);
        created.setUsername(ensureTenantUniqueUsername(targetTenantId, safe(ownerUser.getUsername()), ownerUser.getId()));
        created.setRealName(ownerUser.getRealName());
        created.setPassword(ownerUser.getPassword());
        created.setMobile(ownerUser.getMobile());
        created.setEmail(ownerUser.getEmail());
        created.setDeptId(0L);
        created.setStatus(USER_STATUS_ON_JOB);
        created.setEnabled(true);
        created.setMobileOwnerUserId(ownerUser.getId());
        created.setLoginEnabled(false);
        created.setDeleted(0);
        userService.save(created);
        return created;
    }

    private void applyTenantReq(SysTenant tenant, TenantReq req, SysPackage selectedPackage) {
        tenant.setName(req.name().trim());
        tenant.setCode(req.code().trim());
        tenant.setContactName(trimToNull(req.contactName()));
        tenant.setContactMobile(trimToNull(req.contactMobile()));
        if (selectedPackage != null) {
            LocalDateTime expireTime = req.expireTime() == null || req.expireTime().isBlank()
                    ? tenantSubscriptionService.resolveExpireTime(selectedPackage, null, tenant.getExpireTime())
                    : TenantSubscriptionService.parseDateTime(req.expireTime());
            tenantSubscriptionService.applyPackageToTenant(
                    tenant,
                    selectedPackage,
                    expireTime,
                    normalizePackageStatus(req.packageStatus(), selectedPackage)
            );
        } else {
            tenant.setCurrentPackageId(null);
            tenant.setPackageCode(req.packageCode().trim());
            tenant.setPackageName(req.packageName().trim());
            tenant.setMaxUserCount(req.maxUserCount());
            tenant.setMaxRoleCount(req.maxRoleCount());
            tenant.setMaxFormCount(req.maxFormCount());
            tenant.setMaxProcessCount(req.maxProcessCount());
            tenant.setMaxProjectCount(req.maxProjectCount());
            tenant.setApprovalCenterEnabled(req.approvalCenterEnabled());
            tenant.setProjectEnabled(req.projectEnabled());
            tenant.setOperationAuditEnabled(req.operationAuditEnabled());
            tenant.setThreeMemberSeparationEnabled(req.threeMemberSeparationEnabled());
            tenant.setPrivilegeGuardEnabled(req.privilegeGuardEnabled());
            tenant.setCryptoMode(req.cryptoMode().trim().toUpperCase());
            tenant.setPackageStatus(normalizePackageStatus(req.packageStatus(), null));
            if (req.expireTime() != null && !req.expireTime().isBlank()) {
                tenant.setExpireTime(TenantSubscriptionService.parseDateTime(req.expireTime()));
            }
        }
        tenant.setEnabled(req.enabled());
    }

    private String validateTenantMenuIds(List<Long> menuIds) {
        if (menuIds == null) {
            return null;
        }
        List<Long> normalized = menuIds.stream()
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (normalized.isEmpty()) {
            return null;
        }
        long count = menuService.count(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .in(SysMenu::getId, normalized));
        return count == normalized.size() ? null : "菜单与功能配置包含无效项";
    }

    private String normalizeTenantListStatus(String status) {
        String normalized = status == null ? "ENABLED" : status.trim().toUpperCase();
        return switch (normalized) {
            case "ALL", "DISABLED" -> normalized;
            default -> "ENABLED";
        };
    }

    private LambdaQueryWrapper<SysTenant> buildTenantKeywordWrapper(String keyword) {
        LambdaQueryWrapper<SysTenant> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(SysTenant::getName, keyword.trim()).or().like(SysTenant::getCode, keyword.trim()));
        }
        return wrapper;
    }

    private void saveTenantMenuPermissions(SysTenant tenant, List<Long> menuIds, boolean configured) {
        if (tenant == null || tenant.getId() == null) {
            return;
        }
        Long tenantExternalId = tenant.getTenantId();
        List<Long> normalized = expandMenuWithAncestors(menuIds);
        List<SysTenantMenuPermission> relations = normalized.stream()
                .map(menuId -> {
                    SysMenu menu = menuService.getById(menuId);
                    if (menu == null || !Objects.equals(menu.getTenantId(), AccessControlService.DEFAULT_PLATFORM_TENANT_ID)) {
                        return null;
                    }
                    SysTenantMenuPermission relation = new SysTenantMenuPermission();
                    relation.setTenantId(tenantExternalId);
                    relation.setMenuId(menuId);
                    relation.setPermissionCode(safe(menu.getPerms()));
                    return relation;
                })
                .filter(Objects::nonNull)
                .toList();
        TenantContext.runWithoutTenant(() -> {
            tenantMenuPermissionService.remove(new LambdaQueryWrapper<SysTenantMenuPermission>()
                    .eq(SysTenantMenuPermission::getTenantId, tenantExternalId));
            if (!relations.isEmpty()) {
                tenantMenuPermissionService.saveBatch(relations);
            }
        });
        tenant.setMenuPermissionConfigured(configured);
        tenantService.updateById(tenant);
    }

    private List<Long> expandMenuWithAncestors(List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return List.of();
        }
        Map<Long, SysMenu> menuMap = platformMenus().stream()
                .collect(Collectors.toMap(SysMenu::getId, item -> item, (left, right) -> right));
        LinkedHashSet<Long> expanded = new LinkedHashSet<>();
        for (Long menuId : menuIds.stream().filter(Objects::nonNull).distinct().toList()) {
            Long currentId = menuId;
            while (currentId != null && currentId > 0 && expanded.add(currentId)) {
                SysMenu current = menuMap.get(currentId);
                currentId = current == null ? null : current.getParentId();
            }
        }
        return expanded.stream().toList();
    }

    private List<SysTenantMenuPermission> tenantMenuPermissionRows(Long tenantId) {
        return TenantContext.callWithoutTenant(() -> tenantMenuPermissionService.list(new LambdaQueryWrapper<SysTenantMenuPermission>()
                .eq(SysTenantMenuPermission::getTenantId, tenantId)
                .orderByAsc(SysTenantMenuPermission::getId)));
    }

    private List<SysMenu> platformMenus() {
        return menuService.list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
    }

    private SysPackage resolveTenantPackage(Long packageId, String packageCode) {
        if (packageId != null) {
            return tenantSubscriptionService.enabledPackageById(packageId).orElse(null);
        }
        if (packageCode == null || packageCode.isBlank()) {
            return null;
        }
        return tenantSubscriptionService.enabledPackageByCode(packageCode).orElse(null);
    }

    private String normalizePackageStatus(String packageStatus, SysPackage selectedPackage) {
        if (packageStatus != null && !packageStatus.isBlank()) {
            return packageStatus.trim().toUpperCase();
        }
        return selectedPackage != null && Boolean.TRUE.equals(selectedPackage.getTrialPackage()) ? "TRIAL_ACTIVE" : "ACTIVE";
    }

    private List<Long> normalizeCreateUserRoleIds(Long tenantId, List<Long> roleIds) {
        if (tenantDefaultRoleService.isFirstUserForTenant(tenantId)) {
            return tenantDefaultRoleService.suggestedRoleIdsForNewUser(tenantId);
        }
        if (roleIds != null && !roleIds.isEmpty()) {
            return roleIds.stream().filter(Objects::nonNull).distinct().toList();
        }
        return tenantDefaultRoleService.suggestedRoleIdsForNewUser(tenantId);
    }

    private List<Long> normalizeUpdateUserRoleIds(Long tenantId, Long userId, List<Long> roleIds) {
        if (roleIds != null && !roleIds.isEmpty()) {
            return roleIds.stream().filter(Objects::nonNull).distinct().toList();
        }
        List<Long> existingRoleIds = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                        .eq(SysUserRole::getTenantId, tenantId)
                        .eq(SysUserRole::getUserId, userId))
                .stream()
                .map(SysUserRole::getRoleId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (!existingRoleIds.isEmpty()) {
            return existingRoleIds;
        }
        return tenantDefaultRoleService.suggestedRoleIdsForNewUser(tenantId);
    }

    private void saveUserRoles(Long tenantId, Long userId, List<Long> roleIds) {
        TenantContext.runWithoutTenant(() -> {
            List<SysUserRole> existingRelations = userRoleService.list(new LambdaQueryWrapper<SysUserRole>()
                    .eq(SysUserRole::getTenantId, tenantId)
                    .eq(SysUserRole::getUserId, userId));
            Set<Long> targetRoleIds = roleIds == null ? Set.of() : roleIds.stream()
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));
            Set<Long> existingRoleIds = existingRelations.stream()
                    .map(SysUserRole::getRoleId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(LinkedHashSet::new));

            if (!existingRelations.isEmpty()) {
                List<Long> removeIds = existingRelations.stream()
                        .filter(item -> !targetRoleIds.contains(item.getRoleId()))
                        .map(SysUserRole::getId)
                        .filter(Objects::nonNull)
                        .toList();
                if (!removeIds.isEmpty()) {
                    userRoleService.removeByIds(removeIds);
                }
            }

            if (targetRoleIds.isEmpty()) {
                return;
            }

            Optional<SysUser> operator = accessControlService.currentUser();
            Long operatorId = operator.map(SysUser::getId).orElse(0L);
            String operatorName = operator
                    .map(user -> {
                        String realName = trimToNull(user.getRealName());
                        return realName == null ? safe(user.getUsername()) : realName;
                    })
                    .orElse("系统");

            List<SysUserRole> list = targetRoleIds.stream()
                    .filter(roleId -> !existingRoleIds.contains(roleId))
                    .map(roleId -> {
                        SysUserRole relation = new SysUserRole();
                        relation.setTenantId(tenantId);
                        relation.setUserId(userId);
                        relation.setRoleId(roleId);
                        relation.setCreateBy(operatorId);
                        relation.setCreateByName(operatorName);
                        return relation;
                    }).toList();
            if (!list.isEmpty()) {
                userRoleService.saveBatch(list);
            }
        });
    }

    private void ensureUserTenantBinding(Long userId, Long tenantId, String relationType) {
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
                relation.setRelationType(relationType == null || relationType.isBlank() ? "PERMANENT" : relationType.trim().toUpperCase());
                relation.setExpireTime(null);
                userTenantService.save(relation);
                return;
            }
            relation.setEnabled(true);
            relation.setRelationType(relationType == null || relationType.isBlank() ? safe(relation.getRelationType()) : relationType.trim().toUpperCase());
            if (relation.getRelationType() == null || relation.getRelationType().isBlank()) {
                relation.setRelationType("PERMANENT");
            }
            relation.setExpireTime(null);
            userTenantService.updateById(relation);
        });
    }

    private String resolveBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        String token = authorization.substring(7).trim();
        return token.isBlank() ? null : token;
    }

    private void saveRoleRelations(Long tenantId, Long roleId, List<Long> menuIds, List<Long> deptIds, List<RoleFieldPermissionReq> fieldPermissions) {
        roleMenuService.remove(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        roleDeptService.remove(new LambdaQueryWrapper<SysRoleDept>().eq(SysRoleDept::getRoleId, roleId));
        roleFieldPermissionService.remove(new LambdaQueryWrapper<SysRoleFieldPermission>().eq(SysRoleFieldPermission::getRoleId, roleId));
        if (menuIds != null && !menuIds.isEmpty()) {
            List<SysRoleMenu> menus = menuIds.stream().distinct().map(menuId -> {
                SysRoleMenu relation = new SysRoleMenu();
                relation.setTenantId(tenantId);
                relation.setRoleId(roleId);
                relation.setMenuId(menuId);
                return relation;
            }).toList();
            roleMenuService.saveBatch(menus);
        }
        if (deptIds != null && !deptIds.isEmpty()) {
            List<SysRoleDept> depts = deptIds.stream().distinct().map(deptId -> {
                SysRoleDept relation = new SysRoleDept();
                relation.setTenantId(tenantId);
                relation.setRoleId(roleId);
                relation.setDeptId(deptId);
                return relation;
            }).toList();
            roleDeptService.saveBatch(depts);
        }
        if (fieldPermissions != null && !fieldPermissions.isEmpty()) {
            List<SysRoleFieldPermission> relations = fieldPermissions.stream()
                    .map(item -> {
                        SysRoleFieldPermission relation = new SysRoleFieldPermission();
                        relation.setTenantId(tenantId);
                        relation.setRoleId(roleId);
                        relation.setModuleCode(item.moduleCode().trim());
                        relation.setFieldKey(item.fieldKey().trim());
                        relation.setVisible(item.visible());
                        relation.setEditable(Boolean.TRUE.equals(item.visible()) && Boolean.TRUE.equals(item.editable()));
                        return relation;
                    }).toList();
            roleFieldPermissionService.saveBatch(relations);
        }
    }

    private void applyMenuReq(SysMenu menu, MenuReq req) {
        menu.setParentId(req.parentId() == null ? 0L : req.parentId());
        menu.setName(req.name().trim());
        menu.setMenuName(req.name().trim());
        menu.setPath(trimToNull(req.path()));
        menu.setComponent(trimToNull(req.component()));
        menu.setPerms(trimToNull(req.perms()));
        menu.setIcon(trimToNull(req.icon()));
        menu.setType(req.type());
        menu.setMenuType(req.type());
        menu.setSort(req.sort() == null ? 0 : req.sort());
        menu.setVisible(true);
        menu.setEnabled(req.enabled());
    }

    private String validateMenuReq(SysMenu currentMenu, MenuReq req) {
        if (!List.of(1, 2).contains(req.type())) {
            return "菜单类型无效";
        }
        if (Integer.valueOf(2).equals(req.type()) && currentMenu != null
                && menuService.count(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, currentMenu.getId())) > 0) {
            return "存在下级菜单时不能改为按钮";
        }
        Long parentId = req.parentId() == null ? 0L : req.parentId();
        if (parentId > 0) {
            SysMenu parent = menuService.getById(parentId);
            if (parent == null || !Objects.equals(parent.getTenantId(), AccessControlService.DEFAULT_PLATFORM_TENANT_ID)) {
                return "上级菜单不存在";
            }
            if (Integer.valueOf(2).equals(parent.getType())) {
                return "按钮类型不能作为上级菜单";
            }
            if (currentMenu != null && Objects.equals(parentId, currentMenu.getId())) {
                return "上级菜单不能选择自己";
            }
            if (currentMenu != null && isDescendantMenu(parentId, currentMenu.getId())) {
                return "上级菜单不能选择下级菜单";
            }
        }
        String path = trimToNull(req.path());
        if (path != null && menuService.count(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .eq(SysMenu::getPath, path)
                .ne(currentMenu != null && currentMenu.getId() != null, SysMenu::getId, currentMenu == null ? null : currentMenu.getId())) > 0) {
            return "菜单路径已存在";
        }
        String perms = trimToNull(req.perms());
        if (perms != null && menuService.count(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .eq(SysMenu::getPerms, perms)
                .ne(currentMenu != null && currentMenu.getId() != null, SysMenu::getId, currentMenu == null ? null : currentMenu.getId())) > 0) {
            return "权限标识已存在";
        }
        return null;
    }

    private List<Map<String, Object>> buildDeptTree(List<SysDept> depts) {
        Map<Long, SysUser> leaderMap = deptLeaderMap(depts);
        Map<Long, List<SysDept>> grouped = depts.stream().collect(Collectors.groupingBy(dept -> Optional.ofNullable(dept.getParentId()).orElse(0L)));
        return buildDeptChildren(grouped, 0L, leaderMap);
    }

    private List<Map<String, Object>> buildDeptChildren(Map<Long, List<SysDept>> grouped, Long parentId, Map<Long, SysUser> leaderMap) {
        return grouped.getOrDefault(parentId, List.of()).stream().map(dept -> {
            List<Map<String, Object>> children = buildDeptChildren(grouped, dept.getId(), leaderMap);
            SysUser leader = dept.getLeaderUserId() == null ? null : leaderMap.get(dept.getLeaderUserId());
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", dept.getId());
            node.put("parentId", dept.getParentId());
            node.put("orgCategory", safe(dept.getOrgCategory()));
            node.put("orgType", safe(dept.getOrgType()));
            node.put("name", dept.getName());
            node.put("leaderUserId", dept.getLeaderUserId() == null ? 0L : dept.getLeaderUserId());
            node.put("leaderName", leader == null ? "" : displayName(leader));
            node.put("externalContactName", safe(dept.getExternalContactName()));
            node.put("externalContactPhone", safe(dept.getExternalContactPhone()));
            node.put("creditCode", safe(dept.getCreditCode()));
            node.put("qualificationLevel", safe(dept.getQualificationLevel()));
            node.put("sort", dept.getSort());
            node.put("enabled", Boolean.TRUE.equals(dept.getEnabled()));
            node.put("children", children);
            return node;
        }).toList();
    }

    private Map<Long, SysUser> deptLeaderMap(List<SysDept> depts) {
        List<Long> leaderIds = depts.stream()
                .map(SysDept::getLeaderUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (leaderIds.isEmpty()) {
            return Map.of();
        }
        return userService.listByIds(leaderIds).stream()
                .collect(Collectors.toMap(SysUser::getId, user -> user));
    }

    private List<Map<String, Object>> deptLeaderOptions(Long tenantId) {
        return userService.list(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getTenantId, tenantId)
                        .eq(SysUser::getEnabled, true)
                        .eq(SysUser::getStatus, USER_STATUS_ON_JOB)
                        .orderByAsc(SysUser::getDeptId)
                        .orderByAsc(SysUser::getId))
                .stream()
                .map(user -> Map.<String, Object>of(
                        "id", user.getId(),
                        "name", displayName(user),
                        "deptId", user.getDeptId() == null || user.getDeptId() <= 0 ? 0L : user.getDeptId(),
                        "deptName", user.getDeptId() == null || user.getDeptId() <= 0 ? tenantDirectLabel(tenantId) : deptName(user.getDeptId())
                ))
                .toList();
    }

    private List<Map<String, Object>> buildMenuTree(List<SysMenu> menus) {
        Map<Long, List<SysMenu>> grouped = menus.stream().collect(Collectors.groupingBy(menu -> Optional.ofNullable(menu.getParentId()).orElse(0L)));
        return buildMenuChildren(grouped, 0L);
    }

    private List<Map<String, Object>> buildMenuChildren(Map<Long, List<SysMenu>> grouped, Long parentId) {
        return grouped.getOrDefault(parentId, List.of()).stream()
                .sorted(Comparator.comparing((SysMenu menu) -> menu.getSort() == null ? 0 : menu.getSort())
                        .thenComparing(menu -> menu.getId() == null ? 0L : menu.getId()))
                .map(menu -> {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", menu.getId());
            node.put("parentId", Optional.ofNullable(menu.getParentId()).orElse(0L));
            node.put("name", menu.getName());
            node.put("path", safe(menu.getPath()));
            node.put("component", safe(menu.getComponent()));
            node.put("perms", safe(menu.getPerms()));
            node.put("type", menu.getType() == null ? 1 : menu.getType());
            node.put("icon", safe(menu.getIcon()));
            node.put("sort", menu.getSort() == null ? 0 : menu.getSort());
            node.put("enabled", Boolean.TRUE.equals(menu.getEnabled()));
            node.put("children", buildMenuChildren(grouped, menu.getId()));
            return node;
        }).toList();
    }

    private List<Map<String, Object>> buildMenuParentOptions(List<SysMenu> menus) {
        List<Map<String, Object>> list = new java.util.ArrayList<>();
        list.add(Map.of("id", 0L, "name", "顶级菜单"));
        appendMenuParentOptions(list, buildMenuTree(menus), 0);
        return list;
    }

    private void appendMenuParentOptions(List<Map<String, Object>> collector, List<Map<String, Object>> nodes, int depth) {
        for (Map<String, Object> node : nodes) {
            if (Integer.valueOf(String.valueOf(node.getOrDefault("type", 1))) == 1) {
                collector.add(Map.of(
                        "id", node.get("id"),
                        "name", "  ".repeat(Math.max(0, depth)) + String.valueOf(node.get("name"))
                ));
            }
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> children = (List<Map<String, Object>>) node.get("children");
            appendMenuParentOptions(collector, children == null ? List.of() : children, depth + 1);
        }
    }

    private List<Map<String, Object>> accessibleTenantMaps() {
        return accessControlService.accessibleTenants().stream()
                .sorted((left, right) -> Long.compare(left.getId(), right.getId()))
                .map(tenant -> Map.<String, Object>of(
                        "id", tenantIdentityService.externalTenantIdOf(tenant),
                        "name", tenant.getName(),
                        "code", tenant.getCode(),
                        "packageCode", safe(tenant.getPackageCode()),
                        "packageName", safe(tenant.getPackageName()),
                        "enabled", Boolean.TRUE.equals(tenant.getEnabled())
                ))
                .toList();
    }

    private List<Map<String, Object>> accessibleEnabledTenantMaps() {
        return accessibleTenantMaps().stream()
                .filter(item -> Boolean.TRUE.equals(item.get("enabled")))
                .toList();
    }

    private List<Map<String, Object>> operableTenantMapsForCurrentContext() {
        return accessControlService.operableTenantsForCurrentContext().stream()
                .sorted((left, right) -> Long.compare(left.getId(), right.getId()))
                .map(tenant -> Map.<String, Object>of(
                        "id", tenantIdentityService.externalTenantIdOf(tenant),
                        "name", tenant.getName(),
                        "code", tenant.getCode(),
                        "packageCode", safe(tenant.getPackageCode()),
                        "packageName", safe(tenant.getPackageName()),
                        "enabled", Boolean.TRUE.equals(tenant.getEnabled())
                ))
                .toList();
    }

    private List<Map<String, Object>> supportedRoleAccessLevels() {
        List<Map<String, Object>> all = List.of(
                Map.of("code", AccessControlService.ACCESS_LEVEL_PLATFORM_ADMIN, "label", "平台管理员", "description", "可管理平台与全部租户"),
                Map.of("code", AccessControlService.ACCESS_LEVEL_TENANT_ADMIN, "label", "租户管理员", "description", "可管理当前租户的组织、用户、角色与审批配置"),
                Map.of("code", AccessControlService.ACCESS_LEVEL_TENANT_USER, "label", "租户用户", "description", "仅处理业务与被授权菜单按钮")
        );
        boolean platformTenant = Objects.equals(AccessControlService.DEFAULT_PLATFORM_TENANT_ID, currentTenantId());
        if (accessControlService.isPlatformAdmin() || accessControlService.isTenantAdmin()) {
            return platformTenant
                    ? all
                    : all.stream()
                    .filter(item -> !AccessControlService.ACCESS_LEVEL_PLATFORM_ADMIN.equals(item.get("code")))
                    .toList();
        }
        return List.of();
    }

    private String displayRoleAccessLevel(SysRole role) {
        String rawAccessLevel = role == null ? null : trimToNull(role.getAccessLevel());
        String normalized = accessControlService.normalizeAccessLevel(rawAccessLevel);
        if (rawAccessLevel != null && normalized != null) {
            return normalized;
        }
        if (role != null && AccessControlService.ROLE_CODE_SUPER_ADMIN.equalsIgnoreCase(role.getCode())) {
            return AccessControlService.ACCESS_LEVEL_PLATFORM_ADMIN;
        }
        if (role != null && AccessControlService.ROLE_CODE_TENANT_ADMIN.equalsIgnoreCase(role.getCode())) {
            return AccessControlService.ACCESS_LEVEL_TENANT_ADMIN;
        }
        return AccessControlService.ACCESS_LEVEL_TENANT_USER;
    }

    private boolean ensureTenantAccessible(Long tenantId) {
        return accessControlService.accessibleTenants().stream().anyMatch(tenant -> Objects.equals(tenant.getTenantId(), tenantId));
    }

    private boolean ensureTenantOperable(Long tenantId) {
        return accessControlService.canOperateTenantFromCurrentContext(tenantId);
    }

    private boolean tenantEnabled(Long tenantId) {
        SysTenant tenant = tenantIdentityService.tenantByExternalId(tenantId);
        return tenant != null && Boolean.TRUE.equals(tenant.getEnabled());
    }

    private boolean deptExistsInTenant(Long tenantId, Long deptId) {
        return deptService.count(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .eq(SysDept::getId, deptId)) > 0;
    }

    private boolean deptLeaderValid(Long tenantId, Long leaderUserId, String orgCategory) {
        if (!ORG_CATEGORY_INTERNAL.equals(orgCategory)) {
            return leaderUserId == null || leaderUserId <= 0;
        }
        if (leaderUserId == null || leaderUserId <= 0) {
            return true;
        }
        SysUser user = userService.getById(leaderUserId);
        return user != null
                && Objects.equals(user.getTenantId(), tenantId)
                && Boolean.TRUE.equals(user.getEnabled())
                && Objects.equals(user.getStatus(), USER_STATUS_ON_JOB);
    }

    private String normalizeOrgCategory(String orgCategory) {
        String normalized = trimToNull(orgCategory);
        if (normalized == null) {
            return ORG_CATEGORY_INTERNAL;
        }
        String upper = normalized.toUpperCase();
        return ORG_CATEGORY_EXTERNAL.equals(upper) ? ORG_CATEGORY_EXTERNAL : ORG_CATEGORY_INTERNAL;
    }

    private String normalizeOrgType(String orgType) {
        String normalized = trimToNull(orgType);
        if (normalized == null) {
            return ORG_TYPE_FUNCTIONAL_DEPT;
        }
        return normalized.toUpperCase();
    }

    private String normalizeDeptCategory(SysDept dept) {
        return normalizeOrgCategory(dept == null ? null : dept.getOrgCategory());
    }

    private String normalizeDeptType(SysDept dept) {
        return normalizeOrgType(dept == null ? null : dept.getOrgType());
    }

    private String validateDeptRule(SysDept currentDept, String orgCategory, String orgType, SysDept parentDept) {
        String parentCategory = normalizeDeptCategory(parentDept);
        String parentType = normalizeDeptType(parentDept);
        if (ORG_CATEGORY_INTERNAL.equals(orgCategory)) {
            if (!INTERNAL_ORG_TYPES.contains(orgType)) {
                return "内部组织类型不合法";
            }
            if (parentDept == null) {
                if (!ORG_TYPE_GROUP.equals(orgType)) {
                    return "内部组织仅集团可设为顶级组织";
                }
                return null;
            }
            if (!ORG_CATEGORY_INTERNAL.equals(parentCategory)) {
                return "不可在外部组织下创建内部组织";
            }
            Set<String> allowedParents = INTERNAL_PARENT_RULES.getOrDefault(orgType, Set.of());
            if (!allowedParents.contains(parentType)) {
                return "内部组织层级不符合规范";
            }
            return null;
        }
        if (!EXTERNAL_ORG_TYPES.contains(orgType)) {
            return "外部组织类型不合法";
        }
        if (parentDept == null) {
            return "外部组织必须选择上级组织";
        }
        if (!ORG_CATEGORY_INTERNAL.equals(parentCategory) || !EXTERNAL_PARENT_INTERNAL_TYPES.contains(parentType)) {
            return "外部组织仅可挂在集团/分公司/项目部下";
        }
        return null;
    }

    private boolean deptIdValid(Long tenantId, Long deptId) {
        return deptId == null || deptId <= 0 || deptExistsInTenant(tenantId, deptId);
    }

    private boolean deptIdsExistInTenant(Long tenantId, List<Long> deptIds) {
        if (deptIds == null || deptIds.isEmpty()) {
            return true;
        }
        return deptService.count(new LambdaQueryWrapper<SysDept>()
                .eq(SysDept::getTenantId, tenantId)
                .in(SysDept::getId, deptIds)) == deptIds.stream().distinct().count();
    }

    private boolean roleIdsExistInTenant(Long tenantId, List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            return false;
        }
        return roleService.count(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getTenantId, tenantId)
                .in(SysRole::getId, roleIds)) == roleIds.stream().distinct().count();
    }

    private boolean menuIdsExist(List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) {
            return false;
        }
        return menuService.count(new LambdaQueryWrapper<SysMenu>().in(SysMenu::getId, menuIds)) == menuIds.stream().distinct().count();
    }

    private boolean isDescendantDept(Long tenantId, Long parentId, Long currentId) {
        if (parentId == null || parentId <= 0) {
            return false;
        }
        Set<Long> descendants = accessControlService.expandDeptIds(tenantId, List.of(currentId));
        return descendants.contains(parentId);
    }

    private boolean isDescendantMenu(Long targetParentId, Long currentId) {
        if (targetParentId == null || targetParentId <= 0 || currentId == null) {
            return false;
        }
        List<SysMenu> menus = menuService.list(new LambdaQueryWrapper<SysMenu>()
                .eq(SysMenu::getTenantId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                .orderByAsc(SysMenu::getSort)
                .orderByAsc(SysMenu::getId));
        Map<Long, List<Long>> childrenMap = menus.stream().collect(Collectors.groupingBy(
                menu -> Optional.ofNullable(menu.getParentId()).orElse(0L),
                Collectors.mapping(SysMenu::getId, Collectors.toList())
        ));
        java.util.ArrayDeque<Long> queue = new java.util.ArrayDeque<>(List.of(currentId));
        Set<Long> descendants = new LinkedHashSet<>();
        while (!queue.isEmpty()) {
            Long menuId = queue.poll();
            for (Long childId : childrenMap.getOrDefault(menuId, List.of())) {
                if (descendants.add(childId)) {
                    queue.offer(childId);
                }
            }
        }
        return descendants.contains(targetParentId);
    }

    private Long currentTenantId() {
        Long tenantId = TenantContext.getTenantId();
        return tenantId != null ? tenantId : AccessControlService.DEFAULT_PLATFORM_TENANT_ID;
    }

    private Long internalTenantIdOrNull(Long externalTenantId) {
        return tenantIdentityService.normalizeTenantIdentifier(externalTenantId);
    }

    private Long resolveOperableInternalTenantId(Long externalTenantId) {
        return externalTenantId == null ? currentTenantId() : internalTenantIdOrNull(externalTenantId);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String displayName(SysUser user) {
        if (user == null) {
            return "-";
        }
        return trimToNull(user.getRealName()) == null ? safe(user.getUsername()) : user.getRealName().trim();
    }

    private String deptName(Long deptId) {
        if (deptId == null || deptId <= 0) {
            return "-";
        }
        SysDept dept = deptService.getById(deptId);
        return dept == null ? "-" : safe(dept.getName());
    }

    private String tenantDirectLabel(Long tenantId) {
        if (tenantId == null || tenantId <= 0) {
            return "租户直属";
        }
        SysTenant tenant = tenantIdentityService.tenantByExternalId(tenantId);
        String tenantName = tenant == null ? "" : safe(tenant.getName());
        return tenantName.isBlank() ? "租户直属" : tenantName + "（直属）";
    }

    private Long normalizeDeptId(Long deptId) {
        return deptId == null || deptId <= 0 ? 0L : deptId;
    }

    private String ensureTenantUniqueUsername(Long tenantId, String preferredUsername, Long ownerUserId) {
        String base = trimToNull(preferredUsername);
        if (base == null) {
            String suffix = ownerUserId == null ? String.valueOf(System.currentTimeMillis()) : String.valueOf(ownerUserId);
            base = "tenant_admin_" + suffix;
        }
        base = base + "_t" + tenantId;
        String candidate = base;
        int index = 1;
        while (userService.count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, candidate)) > 0) {
            index += 1;
            candidate = base + "_" + index;
        }
        return candidate;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static Map<String, String> option(String value, String label) {
        return Map.of("value", value, "label", label);
    }

    private boolean validRoleDataScope(String dataScope) {
        if (dataScope == null || dataScope.isBlank()) {
            return false;
        }
        Set<String> allowedScopes = accessControlService.supportedDataScopes().stream()
                .map(item -> String.valueOf(item.get("code")))
                .collect(Collectors.toSet());
        return allowedScopes.contains(dataScope.trim());
    }

    private List<Map<String, Object>> defaultRoleFieldPermissions() {
        return fieldPermissionMetadataService.modules().stream()
                .flatMap(module -> module.fields().stream()
                        .map(field -> Map.<String, Object>of(
                                "moduleCode", module.moduleCode(),
                                "fieldKey", field.fieldKey(),
                                "visible", true,
                                "editable", true
                        )))
                .toList();
    }

    private List<RoleFieldPermissionReq> normalizeFieldPermissions(List<RoleFieldPermissionReq> fieldPermissions) {
        if (fieldPermissions == null || fieldPermissions.isEmpty()) {
            return defaultRoleFieldPermissions().stream()
                    .map(item -> new RoleFieldPermissionReq(
                            String.valueOf(item.get("moduleCode")),
                            String.valueOf(item.get("fieldKey")),
                            Boolean.TRUE.equals(item.get("visible")),
                            Boolean.TRUE.equals(item.get("editable"))
                    ))
                    .toList();
        }
        return fieldPermissions.stream()
                .filter(Objects::nonNull)
                .toList();
    }

    private String validateFieldPermissions(List<RoleFieldPermissionReq> fieldPermissions) {
        List<RoleFieldPermissionReq> normalized = normalizeFieldPermissions(fieldPermissions);
        Set<String> keys = new LinkedHashSet<>();
        for (RoleFieldPermissionReq permission : normalized) {
            if (permission.moduleCode() == null || permission.moduleCode().isBlank() || permission.fieldKey() == null || permission.fieldKey().isBlank()) {
                return "字段权限配置不完整";
            }
            if (!fieldPermissionMetadataService.hasModule(permission.moduleCode().trim())
                    || !fieldPermissionMetadataService.hasField(permission.moduleCode().trim(), permission.fieldKey().trim())) {
                return "字段权限包含无效字段";
            }
            if (!keys.add(permission.moduleCode().trim() + "::" + permission.fieldKey().trim())) {
                return "字段权限存在重复配置";
            }
            if (!Boolean.TRUE.equals(permission.visible()) && Boolean.TRUE.equals(permission.editable())) {
                return "隐藏字段不能配置为可编辑";
            }
        }
        return null;
    }

    private Map<String, Object> fieldPermissionMap(Map<String, Map<String, AccessControlService.FieldAccess>> accessMap) {
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        accessMap.forEach((moduleCode, fields) -> {
            LinkedHashMap<String, Object> fieldMap = new LinkedHashMap<>();
            fields.forEach((fieldKey, access) -> fieldMap.put(fieldKey, Map.of(
                    "visible", access.visible(),
                    "editable", access.editable()
            )));
            result.put(moduleCode, fieldMap);
        });
        return result;
    }

    private List<Map<String, Object>> buildOptionGroups(Collection<String> typeCodes, boolean includeDisabled) {
        LinkedHashMap<String, List<SysOption>> grouped = new LinkedHashMap<>(optionService.groupedOptions(typeCodes, includeDisabled));
        boolean includePlatformConfig = accessControlService.canManageAllTenants()
                && (typeCodes == null || typeCodes.isEmpty() || typeCodes.stream().anyMatch(PLATFORM_CONFIG_TYPE_CODE::equals));
        if (includePlatformConfig && !grouped.containsKey(PLATFORM_CONFIG_TYPE_CODE)) {
            grouped.put(PLATFORM_CONFIG_TYPE_CODE, List.of(
                    defaultSystemNameOption(),
                    defaultWorkbenchWelcomeTitleOption(),
                    defaultWorkbenchWelcomeDescOption(),
                    defaultWorkbenchIllustrationOption(),
                    defaultLoginPageSloganOption(),
                    defaultLoginPageDescOption(),
                    defaultLoginFormTitleOption(),
                    defaultLoginTipOption(),
                    defaultLoginBtnTextOption(),
                    defaultLoginSlideTipOption(),
                    defaultLoginTabSmsOption(),
                    defaultLoginTabPasswordOption(),
                    defaultLoginTabRegisterOption(),
                    defaultLoginWechatEntryOption(),
                    defaultLoginMobilePlaceholderOption(),
                    defaultLoginAccountPlaceholderOption(),
                    defaultLoginPasswordPlaceholderOption(),
                    defaultLoginCodePlaceholderOption(),
                    defaultLoginRegisterTipOption()
            ));
        }
        return grouped.entrySet().stream().map(entry -> {
            List<SysOption> options = entry.getValue();
            String typeName = options.isEmpty() ? "" : safe(options.get(0).getTypeName());
            return Map.<String, Object>of(
                    "typeCode", entry.getKey(),
                    "typeName", typeName,
                    "items", options.stream().map(option -> Map.<String, Object>of(
                            "id", option.getId(),
                            "itemValue", safe(option.getItemValue()),
                            "itemLabel", safe(option.getItemLabel()),
                            "sort", option.getSort() == null ? 0 : option.getSort(),
                            "enabled", Boolean.TRUE.equals(option.getEnabled()),
                            "remark", safe(option.getRemark())
                    )).toList()
            );
        }).toList();
    }

    private String resolveSystemName() {
        return resolvePlatformConfigValue(SYSTEM_NAME_ITEM_VALUE, DEFAULT_SYSTEM_NAME);
    }

    private String resolvePlatformConfigValue(String itemValue, String defaultValue) {
        return optionService.list(new LambdaQueryWrapper<SysOption>()
                        .eq(SysOption::getTypeCode, PLATFORM_CONFIG_TYPE_CODE)
                        .eq(SysOption::getItemValue, itemValue)
                        .eq(SysOption::getEnabled, true)
                        .orderByAsc(SysOption::getSort)
                        .orderByAsc(SysOption::getId)
                        .last("limit 1"))
                .stream()
                .findFirst()
                .map(SysOption::getItemLabel)
                .map(String::trim)
                .filter(item -> !item.isBlank())
                .orElse(defaultValue);
    }

    private SysOption defaultSystemNameOption() {
        SysOption option = new SysOption();
        option.setTypeCode(PLATFORM_CONFIG_TYPE_CODE);
        option.setTypeName(PLATFORM_CONFIG_TYPE_NAME);
        option.setItemValue(SYSTEM_NAME_ITEM_VALUE);
        option.setItemLabel(DEFAULT_SYSTEM_NAME);
        option.setSort(1);
        option.setEnabled(true);
        option.setRemark("全局系统名称");
        return option;
    }

    private SysOption defaultWorkbenchWelcomeTitleOption() {
        SysOption option = new SysOption();
        option.setTypeCode(PLATFORM_CONFIG_TYPE_CODE);
        option.setTypeName(PLATFORM_CONFIG_TYPE_NAME);
        option.setItemValue(WORKBENCH_WELCOME_TITLE_ITEM_VALUE);
        option.setItemLabel(DEFAULT_WORKBENCH_WELCOME_TITLE);
        option.setSort(2);
        option.setEnabled(true);
        option.setRemark("工作台欢迎语标题");
        return option;
    }

    private SysOption defaultWorkbenchWelcomeDescOption() {
        SysOption option = new SysOption();
        option.setTypeCode(PLATFORM_CONFIG_TYPE_CODE);
        option.setTypeName(PLATFORM_CONFIG_TYPE_NAME);
        option.setItemValue(WORKBENCH_WELCOME_DESC_ITEM_VALUE);
        option.setItemLabel(DEFAULT_WORKBENCH_WELCOME_DESC);
        option.setSort(3);
        option.setEnabled(true);
        option.setRemark("工作台欢迎语描述");
        return option;
    }

    private SysOption defaultWorkbenchIllustrationOption() {
        SysOption option = new SysOption();
        option.setTypeCode(PLATFORM_CONFIG_TYPE_CODE);
        option.setTypeName(PLATFORM_CONFIG_TYPE_NAME);
        option.setItemValue(WORKBENCH_ILLUSTRATION_ITEM_VALUE);
        option.setItemLabel(DEFAULT_WORKBENCH_ILLUSTRATION_URL);
        option.setSort(4);
        option.setEnabled(true);
        option.setRemark("工作台插画URL，留空使用默认内置插画");
        return option;
    }

    private SysOption defaultLoginPageSloganOption() {
        return optionItem(LOGIN_PAGE_SLOGAN_ITEM_VALUE, DEFAULT_LOGIN_PAGE_SLOGAN, 10, "登录页主标题");
    }

    private SysOption defaultLoginPageDescOption() {
        return optionItem(LOGIN_PAGE_DESC_ITEM_VALUE, DEFAULT_LOGIN_PAGE_DESC, 11, "登录页副标题");
    }

    private SysOption defaultLoginFormTitleOption() {
        return optionItem(LOGIN_FORM_TITLE_ITEM_VALUE, DEFAULT_LOGIN_FORM_TITLE, 12, "登录页右侧标题");
    }

    private SysOption defaultLoginTipOption() {
        return optionItem(LOGIN_TIP_ITEM_VALUE, DEFAULT_LOGIN_TIP, 13, "登录页提示文字");
    }

    private SysOption defaultLoginBtnTextOption() {
        return optionItem(LOGIN_BTN_TEXT_ITEM_VALUE, DEFAULT_LOGIN_BTN_TEXT, 14, "登录按钮文字");
    }

    private SysOption defaultLoginSlideTipOption() {
        return optionItem(LOGIN_SLIDE_TIP_ITEM_VALUE, DEFAULT_LOGIN_SLIDE_TIP, 15, "滑块验证文案");
    }

    private SysOption defaultLoginTabSmsOption() {
        return optionItem(LOGIN_TAB_SMS_ITEM_VALUE, DEFAULT_LOGIN_TAB_SMS, 16, "短信登录标签");
    }

    private SysOption defaultLoginTabPasswordOption() {
        return optionItem(LOGIN_TAB_PASSWORD_ITEM_VALUE, DEFAULT_LOGIN_TAB_PASSWORD, 17, "账号密码登录标签");
    }

    private SysOption defaultLoginTabRegisterOption() {
        return optionItem(LOGIN_TAB_REGISTER_ITEM_VALUE, DEFAULT_LOGIN_TAB_REGISTER, 18, "注册加入标签");
    }

    private SysOption defaultLoginWechatEntryOption() {
        return optionItem(LOGIN_WECHAT_ENTRY_TEXT_ITEM_VALUE, DEFAULT_LOGIN_WECHAT_ENTRY_TEXT, 19, "微信入口文案");
    }

    private SysOption defaultLoginMobilePlaceholderOption() {
        return optionItem(LOGIN_MOBILE_PLACEHOLDER_ITEM_VALUE, DEFAULT_LOGIN_MOBILE_PLACEHOLDER, 20, "手机号输入框占位符");
    }

    private SysOption defaultLoginAccountPlaceholderOption() {
        return optionItem(LOGIN_ACCOUNT_PLACEHOLDER_ITEM_VALUE, DEFAULT_LOGIN_ACCOUNT_PLACEHOLDER, 21, "账号输入框占位符");
    }

    private SysOption defaultLoginPasswordPlaceholderOption() {
        return optionItem(LOGIN_PASSWORD_PLACEHOLDER_ITEM_VALUE, DEFAULT_LOGIN_PASSWORD_PLACEHOLDER, 22, "密码输入框占位符");
    }

    private SysOption defaultLoginCodePlaceholderOption() {
        return optionItem(LOGIN_CODE_PLACEHOLDER_ITEM_VALUE, DEFAULT_LOGIN_CODE_PLACEHOLDER, 23, "验证码输入框占位符");
    }

    private SysOption defaultLoginRegisterTipOption() {
        return optionItem(LOGIN_REGISTER_TIP_ITEM_VALUE, DEFAULT_LOGIN_REGISTER_TIP, 24, "注册页提示文字");
    }

    private SysOption optionItem(String itemValue, String itemLabel, int sort, String remark) {
        SysOption option = new SysOption();
        option.setTypeCode(PLATFORM_CONFIG_TYPE_CODE);
        option.setTypeName(PLATFORM_CONFIG_TYPE_NAME);
        option.setItemValue(itemValue);
        option.setItemLabel(itemLabel);
        option.setSort(sort);
        option.setEnabled(true);
        option.setRemark(remark);
        return option;
    }

    private Map<String, Object> ok(Map<String, Object> data) {
        return Map.of("code", 200, "msg", "ok", "data", data);
    }

    private Map<String, Object> fail(String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of());
    }

    public record StatusReq(@NotNull Boolean enabled) {
    }

    public record TenantReq(
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,64}$", message = "租户编码仅支持字母数字中划线下划线") String code,
            String contactName,
            String contactMobile,
            Long packageId,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{2,32}$", message = "套餐编码格式不正确") String packageCode,
            @NotBlank @Size(max = 64) String packageName,
            String packageStatus,
            @NotNull Integer maxUserCount,
            @NotNull Integer maxRoleCount,
            @NotNull Integer maxFormCount,
            @NotNull Integer maxProcessCount,
            @NotNull Integer maxProjectCount,
            @NotNull Boolean approvalCenterEnabled,
            @NotNull Boolean projectEnabled,
            @NotNull Boolean operationAuditEnabled,
            @NotNull Boolean threeMemberSeparationEnabled,
            @NotNull Boolean privilegeGuardEnabled,
            @NotBlank @Pattern(regexp = "^(STANDARD|GM)$", message = "国密模式仅支持 STANDARD 或 GM") String cryptoMode,
            String expireTime,
            @NotNull Boolean enabled,
            List<Long> menuIds
    ) {
    }

    public record TenantMenuPermissionReq(
            List<Long> menuIds
    ) {
    }

    public record DeptReq(
            Long parentId,
            @Pattern(regexp = "^(|INTERNAL|EXTERNAL)$", message = "组织类别仅支持 INTERNAL 或 EXTERNAL") String orgCategory,
            @Pattern(regexp = "^(|GROUP|BRANCH_COMPANY|FUNCTIONAL_DEPT|PROJECT_TEAM|CONSTRUCTION_UNIT|SUPERVISION_UNIT|SUPPLIER)$", message = "组织类型不合法") String orgType,
            @NotBlank @Size(max = 100) String name,
            Long leaderUserId,
            @Size(max = 64) String externalContactName,
            @Size(max = 32) String externalContactPhone,
            @Size(max = 64) String creditCode,
            @Size(max = 64) String qualificationLevel,
            Integer sort,
            @NotNull Boolean enabled
    ) {
    }

    public record MenuReq(
            Long parentId,
            @NotBlank @Size(max = 100) String name,
            @Pattern(regexp = "^[A-Za-z0-9_./:-]{0,255}$", message = "菜单路径格式不正确") String path,
            @Pattern(regexp = "^[A-Za-z0-9_./-]{0,255}$", message = "组件路径格式不正确") String component,
            @Pattern(regexp = "^[A-Za-z0-9_:,.-]{0,255}$", message = "权限标识格式不正确") String perms,
            @Pattern(regexp = "^[A-Za-z0-9_-]{0,64}$", message = "图标标识格式不正确") String icon,
            @NotNull Integer type,
            Integer sort,
            @NotNull Boolean enabled
    ) {
    }

    public record MenuSortReq(
            @NotBlank @Pattern(regexp = "^(UP|DOWN)$", message = "排序方向仅支持 UP 或 DOWN") String direction
    ) {
    }

    public record RoleReq(
            @NotBlank @Size(max = 64) String code,
            @NotBlank @Size(max = 100) String name,
            @NotBlank String accessLevel,
            @NotBlank String dataScope,
            @NotNull Boolean enabled,
            @NotEmpty List<Long> menuIds,
            List<Long> deptIds,
            List<RoleFieldPermissionReq> fieldPermissions
    ) {
    }

    public record RoleFieldPermissionReq(
            @NotBlank String moduleCode,
            @NotBlank String fieldKey,
            @NotNull Boolean visible,
            @NotNull Boolean editable
    ) {
    }

    public record UserReq(
            Long tenantId,
            Long deptId,
            @NotBlank @Size(min = 2, max = 64) String username,
            @NotBlank @Size(min = 1, max = 64) String realName,
            @NotBlank @Pattern(regexp = "^(\\+?\\d{7,20})$", message = "手机号格式不正确") String mobile,
            String email,
            String password,
            @NotNull Boolean enabled,
            List<Long> roleIds
    ) {
    }

    public record OptionGroupReq(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_:-]{2,64}$", message = "字典类型格式不正确") String typeCode,
            @NotBlank @Size(max = 100) String typeName,
            @NotEmpty List<OptionItemReq> items
    ) {
    }

    public record OptionItemReq(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_:-]{1,64}$", message = "字典值格式不正确") String itemValue,
            @NotBlank @Size(max = 120) String itemLabel,
            Integer sort,
            @NotNull Boolean enabled,
            @Size(max = 255) String remark
    ) {
    }
}
