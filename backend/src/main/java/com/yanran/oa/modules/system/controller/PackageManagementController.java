package com.yanran.oa.modules.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yanran.oa.common.security.AuditOperation;
import com.yanran.oa.common.security.RequirePermission;
import com.yanran.oa.modules.system.entity.SysPackage;
import com.yanran.oa.modules.system.entity.SysPackagePermission;
import com.yanran.oa.modules.system.service.SysPackagePermissionService;
import com.yanran.oa.modules.system.service.SysPackageService;
import com.yanran.oa.modules.system.support.AccessControlService;
import com.yanran.oa.modules.system.support.FeatureCodeCatalog;
import com.yanran.oa.modules.system.support.TenantSubscriptionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@RestController
@RequestMapping("/api/system")
@Validated
public class PackageManagementController {
    private final SysPackageService packageService;
    private final SysPackagePermissionService packagePermissionService;
    private final AccessControlService accessControlService;
    private final TenantSubscriptionService tenantSubscriptionService;

    public PackageManagementController(
            SysPackageService packageService,
            SysPackagePermissionService packagePermissionService,
            AccessControlService accessControlService,
            TenantSubscriptionService tenantSubscriptionService
    ) {
        this.packageService = packageService;
        this.packagePermissionService = packagePermissionService;
        this.accessControlService = accessControlService;
        this.tenantSubscriptionService = tenantSubscriptionService;
    }

    @GetMapping("/packages")
    @RequirePermission(value = {"package:view", "tenant:manage"}, any = true, message = "无权查看套餐中心")
    public Map<String, Object> packages(@RequestParam(required = false) Boolean enabledOnly) {
        boolean platformAdmin = accessControlService.canManageAllTenants();
        LambdaQueryWrapper<SysPackage> wrapper = new LambdaQueryWrapper<SysPackage>()
                .orderByAsc(SysPackage::getSort)
                .orderByAsc(SysPackage::getId);
        if (Boolean.TRUE.equals(enabledOnly) || !platformAdmin) {
            wrapper.eq(SysPackage::getEnabled, true);
        }
        List<Map<String, Object>> list = packageService.list(wrapper).stream().map(this::toPackageRow).toList();
        return ok(Map.of(
                "platformAdmin", platformAdmin,
                "currentSubscription", tenantSubscriptionService.subscriptionSnapshot(currentTenantId()),
                "list", list
        ));
    }

    @GetMapping("/packages/options")
    @RequirePermission(value = {"package:view", "tenant:manage"}, any = true, message = "无权查看套餐选项")
    public Map<String, Object> packageOptions() {
        List<Map<String, Object>> list = packageService.list(new LambdaQueryWrapper<SysPackage>()
                        .eq(SysPackage::getEnabled, true)
                        .orderByAsc(SysPackage::getSort)
                        .orderByAsc(SysPackage::getId))
                .stream()
                .map(item -> Map.<String, Object>of(
                        "id", item.getId(),
                        "code", safe(item.getCode()),
                        "name", safe(item.getName()),
                        "price", item.getPrice() == null ? BigDecimal.ZERO : item.getPrice(),
                        "durationDays", item.getDurationDays() == null ? 0 : item.getDurationDays(),
                        "packageType", safe(item.getPackageType()),
                        "trialPackage", Boolean.TRUE.equals(item.getTrialPackage())
                ))
                .toList();
        return ok(Map.of("list", list));
    }

    @GetMapping("/feature-codes")
    @RequirePermission(value = {"package:view", "tenant:manage"}, any = true, message = "无权查看功能码清单")
    public Map<String, Object> featureCodes() {
        return ok(Map.of(
                "list", FeatureCodeCatalog.items().stream().map(item -> Map.<String, Object>of(
                        "code", item.code(),
                        "module", item.module(),
                        "endpoint", item.endpoint(),
                        "method", item.method(),
                        "description", item.description()
                )).toList()
        ));
    }

    @PostMapping("/packages")
    @Transactional
    @RequirePermission(value = {"package:create"}, message = "无权新增套餐")
    @AuditOperation(module = "package", action = "create", name = "新增套餐", bizType = "PACKAGE", permission = "package:create")
    public Map<String, Object> createPackage(@Valid @RequestBody PackageReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可维护套餐");
        }
        if (packageService.count(new LambdaQueryWrapper<SysPackage>().eq(SysPackage::getCode, req.code().trim())) > 0) {
            return fail("套餐编码已存在");
        }
        String error = validatePackageReq(req);
        if (error != null) {
            return fail(error);
        }
        SysPackage item = new SysPackage();
        applyPackageReq(item, req);
        if (!packageService.save(item)) {
            return fail("套餐保存失败");
        }
        replacePackageFeatures(item.getId(), req.features());
        return ok(Map.of("id", item.getId()));
    }

    @PutMapping("/packages/{id}")
    @Transactional
    @RequirePermission(value = {"package:update"}, message = "无权编辑套餐")
    @AuditOperation(module = "package", action = "update", name = "编辑套餐", bizType = "PACKAGE", permission = "package:update")
    public Map<String, Object> updatePackage(@PathVariable Long id, @Valid @RequestBody PackageReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可维护套餐");
        }
        SysPackage item = packageService.getById(id);
        if (item == null) {
            return fail("套餐不存在");
        }
        if (packageService.count(new LambdaQueryWrapper<SysPackage>()
                .eq(SysPackage::getCode, req.code().trim())
                .ne(SysPackage::getId, id)) > 0) {
            return fail("套餐编码已存在");
        }
        String error = validatePackageReq(req);
        if (error != null) {
            return fail(error);
        }
        applyPackageReq(item, req);
        if (!packageService.updateById(item)) {
            return fail("套餐保存失败");
        }
        replacePackageFeatures(id, req.features());
        return ok(Map.of());
    }

    @PutMapping("/packages/{id}/status")
    @RequirePermission(value = {"package:status"}, message = "无权变更套餐状态")
    @AuditOperation(module = "package", action = "status", name = "变更套餐状态", bizType = "PACKAGE", permission = "package:status")
    public Map<String, Object> packageStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        if (!accessControlService.canManageAllTenants()) {
            return fail("仅平台管理员可维护套餐");
        }
        SysPackage item = packageService.getById(id);
        if (item == null) {
            return fail("套餐不存在");
        }
        item.setEnabled(req.enabled());
        if (!packageService.updateById(item)) {
            return fail("套餐状态保存失败");
        }
        return ok(Map.of());
    }

    private String validatePackageReq(PackageReq req) {
        Set<String> featureCodes = new LinkedHashSet<>();
        for (PackageFeatureReq feature : req.features()) {
            String code = feature.featureCode().trim().toUpperCase();
            if (!FeatureCodeCatalog.codes().contains(code)) {
                return "存在无效功能码: " + feature.featureCode();
            }
            if (!featureCodes.add(code)) {
                return "功能码重复: " + code;
            }
        }
        return null;
    }

    private void applyPackageReq(SysPackage item, PackageReq req) {
        item.setCode(req.code().trim().toUpperCase());
        item.setName(req.name().trim());
        item.setPackageType(req.packageType().trim().toUpperCase());
        item.setPrice(req.price());
        item.setDurationDays(req.durationDays());
        item.setTrialPackage(req.trialPackage());
        item.setDescription(trimToNull(req.description()));
        item.setSort(req.sort());
        item.setEnabled(req.enabled());
        item.setMaxUserCount(req.maxUserCount());
        item.setMaxRoleCount(req.maxRoleCount());
        item.setMaxFormCount(req.maxFormCount());
        item.setMaxProcessCount(req.maxProcessCount());
        item.setMaxProjectCount(req.maxProjectCount());
        item.setApprovalCenterEnabled(req.approvalCenterEnabled());
        item.setProjectEnabled(req.projectEnabled());
        item.setOperationAuditEnabled(req.operationAuditEnabled());
        item.setThreeMemberSeparationEnabled(req.threeMemberSeparationEnabled());
        item.setPrivilegeGuardEnabled(req.privilegeGuardEnabled());
        item.setCryptoMode(req.cryptoMode().trim().toUpperCase());
    }

    private void replacePackageFeatures(Long packageId, List<PackageFeatureReq> features) {
        packagePermissionService.remove(new LambdaQueryWrapper<SysPackagePermission>().eq(SysPackagePermission::getPackageId, packageId));
        if (features == null || features.isEmpty()) {
            return;
        }
        List<SysPackagePermission> rows = features.stream().map(feature -> {
            SysPackagePermission row = new SysPackagePermission();
            row.setPackageId(packageId);
            row.setFeatureCode(feature.featureCode().trim().toUpperCase());
            row.setFeatureName(feature.featureName().trim());
            row.setEnabled(feature.enabled());
            row.setQuotaLimit(feature.quotaLimit());
            row.setRemark(trimToNull(feature.remark()));
            return row;
        }).toList();
        packagePermissionService.saveBatch(rows);
    }

    private Map<String, Object> toPackageRow(SysPackage item) {
        LinkedHashMap<String, Object> row = new LinkedHashMap<>();
        row.put("id", item.getId());
        row.put("code", safe(item.getCode()));
        row.put("name", safe(item.getName()));
        row.put("packageType", safe(item.getPackageType()));
        row.put("price", item.getPrice() == null ? BigDecimal.ZERO : item.getPrice());
        row.put("durationDays", item.getDurationDays() == null ? 0 : item.getDurationDays());
        row.put("trialPackage", Boolean.TRUE.equals(item.getTrialPackage()));
        row.put("description", safe(item.getDescription()));
        row.put("sort", item.getSort() == null ? 0 : item.getSort());
        row.put("enabled", Boolean.TRUE.equals(item.getEnabled()));
        row.put("maxUserCount", item.getMaxUserCount() == null ? 0 : item.getMaxUserCount());
        row.put("maxRoleCount", item.getMaxRoleCount() == null ? 0 : item.getMaxRoleCount());
        row.put("maxFormCount", item.getMaxFormCount() == null ? 0 : item.getMaxFormCount());
        row.put("maxProcessCount", item.getMaxProcessCount() == null ? 0 : item.getMaxProcessCount());
        row.put("maxProjectCount", item.getMaxProjectCount() == null ? 0 : item.getMaxProjectCount());
        row.put("approvalCenterEnabled", Boolean.TRUE.equals(item.getApprovalCenterEnabled()));
        row.put("projectEnabled", Boolean.TRUE.equals(item.getProjectEnabled()));
        row.put("operationAuditEnabled", Boolean.TRUE.equals(item.getOperationAuditEnabled()));
        row.put("threeMemberSeparationEnabled", Boolean.TRUE.equals(item.getThreeMemberSeparationEnabled()));
        row.put("privilegeGuardEnabled", Boolean.TRUE.equals(item.getPrivilegeGuardEnabled()));
        row.put("cryptoMode", safe(item.getCryptoMode()));
        row.put("features", tenantSubscriptionService.packageFeatureRows(item.getId()));
        return row;
    }

    private Long currentTenantId() {
        return accessControlService.currentUser().map(user -> user.getTenantId()).orElse(AccessControlService.DEFAULT_PLATFORM_TENANT_ID);
    }

    private Map<String, Object> ok(Map<String, Object> data) {
        return Map.of("code", 200, "msg", "ok", "data", data);
    }

    private Map<String, Object> fail(String msg) {
        return Map.of("code", 400, "msg", msg, "data", Map.of());
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    public record StatusReq(@NotNull Boolean enabled) {
    }

    public record PackageReq(
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9_:-]{2,64}$", message = "套餐编码格式不正确") String code,
            @NotBlank @Size(max = 100) String name,
            @NotBlank String packageType,
            @NotNull BigDecimal price,
            @NotNull Integer durationDays,
            @NotNull Boolean trialPackage,
            String description,
            @NotNull Integer sort,
            @NotNull Boolean enabled,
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
            @NotEmpty List<PackageFeatureReq> features
    ) {
    }

    public record PackageFeatureReq(
            @NotBlank String featureCode,
            @NotBlank String featureName,
            @NotNull Boolean enabled,
            Integer quotaLimit,
            String remark
    ) {
    }
}
