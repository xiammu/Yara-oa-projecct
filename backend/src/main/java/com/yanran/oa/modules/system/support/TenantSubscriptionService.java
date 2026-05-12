package com.yanran.oa.modules.system.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.entity.SysPackage;
import com.yanran.oa.modules.system.entity.SysPackagePermission;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.service.SysPackagePermissionService;
import com.yanran.oa.modules.system.service.SysPackageService;
import com.yanran.oa.modules.system.service.SysTenantService;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TenantSubscriptionService {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysPackageService packageService;
    private final SysPackagePermissionService packagePermissionService;
    private final SysTenantService tenantService;

    public TenantSubscriptionService(
            SysPackageService packageService,
            SysPackagePermissionService packagePermissionService,
            SysTenantService tenantService
    ) {
        this.packageService = packageService;
        this.packagePermissionService = packagePermissionService;
        this.tenantService = tenantService;
    }

    public Optional<SysPackage> enabledPackageById(Long packageId) {
        if (packageId == null) {
            return Optional.empty();
        }
        SysPackage item = packageService.getById(packageId);
        return item != null && Boolean.TRUE.equals(item.getEnabled()) ? Optional.of(item) : Optional.empty();
    }

    public Optional<SysPackage> enabledPackageByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        SysPackage item = packageService.getOne(new LambdaQueryWrapper<SysPackage>()
                .eq(SysPackage::getCode, code.trim())
                .eq(SysPackage::getEnabled, true)
                .last("limit 1"));
        return Optional.ofNullable(item);
    }

    public SysPackage defaultTrialPackage() {
        SysPackage item = packageService.getOne(new LambdaQueryWrapper<SysPackage>()
                .eq(SysPackage::getTrialPackage, true)
                .eq(SysPackage::getEnabled, true)
                .orderByAsc(SysPackage::getSort)
                .orderByAsc(SysPackage::getId)
                .last("limit 1"));
        if (item != null) {
            return item;
        }
        return enabledPackageByCode("TRIAL")
                .or(() -> enabledPackageByCode("BASIC"))
                .orElseThrow(() -> new IllegalStateException("未配置可用的试用套餐"));
    }

    public void applyPackageToTenant(SysTenant tenant, SysPackage pkg, LocalDateTime expireTime, String packageStatus) {
        Objects.requireNonNull(tenant, "tenant");
        Objects.requireNonNull(pkg, "pkg");
        LocalDateTime now = LocalDateTime.now();
        tenant.setCurrentPackageId(pkg.getId());
        tenant.setPackageCode(safe(pkg.getCode()));
        tenant.setPackageName(safe(pkg.getName()));
        tenant.setMaxUserCount(number(pkg.getMaxUserCount(), 0));
        tenant.setMaxRoleCount(number(pkg.getMaxRoleCount(), 0));
        tenant.setMaxFormCount(number(pkg.getMaxFormCount(), 0));
        tenant.setMaxProcessCount(number(pkg.getMaxProcessCount(), 0));
        tenant.setMaxProjectCount(number(pkg.getMaxProjectCount(), 0));
        tenant.setApprovalCenterEnabled(Boolean.TRUE.equals(pkg.getApprovalCenterEnabled()));
        tenant.setProjectEnabled(Boolean.TRUE.equals(pkg.getProjectEnabled()));
        tenant.setOperationAuditEnabled(Boolean.TRUE.equals(pkg.getOperationAuditEnabled()));
        tenant.setThreeMemberSeparationEnabled(Boolean.TRUE.equals(pkg.getThreeMemberSeparationEnabled()));
        tenant.setPrivilegeGuardEnabled(Boolean.TRUE.equals(pkg.getPrivilegeGuardEnabled()));
        tenant.setCryptoMode(safe(pkg.getCryptoMode()).isBlank() ? "STANDARD" : safe(pkg.getCryptoMode()));
        tenant.setPackageStatus(packageStatus == null || packageStatus.isBlank()
                ? (Boolean.TRUE.equals(pkg.getTrialPackage()) ? "TRIAL_ACTIVE" : "ACTIVE")
                : packageStatus.trim().toUpperCase());
        tenant.setExpireTime(expireTime);
        if (Boolean.TRUE.equals(pkg.getTrialPackage())) {
            tenant.setTrialStartTime(now);
            tenant.setTrialEndTime(expireTime);
        } else {
            tenant.setLastPaidTime(now);
        }
    }

    public Map<String, Object> subscriptionSnapshot(Long tenantId) {
        SysTenant tenant = tenantByTenantId(tenantId);
        if (tenant == null) {
            return Map.of();
        }
        LocalDateTime expireTime = tenant.getExpireTime();
        boolean expired = expireTime != null && expireTime.isBefore(LocalDateTime.now());
        long daysLeft = expireTime == null ? Long.MAX_VALUE : Math.max(0, Duration.between(LocalDateTime.now(), expireTime).toDays());
        LinkedHashMap<String, Object> result = new LinkedHashMap<>();
        result.put("packageId", tenant.getCurrentPackageId() == null ? 0L : tenant.getCurrentPackageId());
        result.put("packageCode", safe(tenant.getPackageCode()));
        result.put("packageName", safe(tenant.getPackageName()));
        result.put("packageStatus", safe(tenant.getPackageStatus()));
        result.put("expireTime", format(tenant.getExpireTime()));
        result.put("trialStartTime", format(tenant.getTrialStartTime()));
        result.put("trialEndTime", format(tenant.getTrialEndTime()));
        result.put("lastPaidTime", format(tenant.getLastPaidTime()));
        result.put("expired", expired);
        result.put("daysLeft", expireTime == null ? -1 : daysLeft);
        result.put("alertMessage", subscriptionAlertMessage(tenant));
        result.put("featureCodes", packageFeatureCodes(tenant));
        result.put("maxUserCount", number(tenant.getMaxUserCount(), 0));
        result.put("maxRoleCount", number(tenant.getMaxRoleCount(), 0));
        result.put("maxFormCount", number(tenant.getMaxFormCount(), 0));
        result.put("maxProcessCount", number(tenant.getMaxProcessCount(), 0));
        result.put("maxProjectCount", number(tenant.getMaxProjectCount(), 0));
        return result;
    }

    public boolean tenantExpired(Long tenantId) {
        SysTenant tenant = tenantByTenantId(tenantId);
        if (tenant == null || tenant.getExpireTime() == null) {
            return false;
        }
        return tenant.getExpireTime().isBefore(LocalDateTime.now());
    }

    public String subscriptionAlertMessage(SysTenant tenant) {
        if (tenant == null || tenant.getExpireTime() == null) {
            return "";
        }
        LocalDateTime now = LocalDateTime.now();
        if (tenant.getExpireTime().isBefore(now)) {
            return safe(tenant.getPackageName()) + "已到期，请尽快续费或升级";
        }
        long daysLeft = Math.max(0, Duration.between(now, tenant.getExpireTime()).toDays());
        if (daysLeft <= 3) {
            return safe(tenant.getPackageName()) + "将在" + daysLeft + "天后到期，请提前处理续费";
        }
        return "";
    }

    public Set<String> packageFeatureCodes(SysTenant tenant) {
        if (tenant == null || tenant.getCurrentPackageId() == null) {
            return Set.of();
        }
        return packagePermissionService.list(new LambdaQueryWrapper<SysPackagePermission>()
                        .eq(SysPackagePermission::getPackageId, tenant.getCurrentPackageId())
                        .eq(SysPackagePermission::getEnabled, true)
                        .orderByAsc(SysPackagePermission::getId))
                .stream()
                .map(SysPackagePermission::getFeatureCode)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(code -> !code.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    public boolean packageFeatureEnabled(Long tenantId, String featureCode) {
        if (featureCode == null || featureCode.isBlank()) {
            return true;
        }
        SysTenant tenant = tenantByTenantId(tenantId);
        if (tenant == null) {
            return false;
        }
        Set<String> codes = packageFeatureCodes(tenant);
        return codes.isEmpty() || codes.contains(featureCode.trim().toUpperCase());
    }

    public LocalDateTime resolveExpireTime(SysPackage pkg, Integer durationDays, LocalDateTime currentExpireTime) {
        int resolvedDuration = durationDays == null || durationDays <= 0 ? number(pkg.getDurationDays(), 0) : durationDays;
        if (resolvedDuration <= 0) {
            return currentExpireTime;
        }
        LocalDateTime base = currentExpireTime != null && currentExpireTime.isAfter(LocalDateTime.now()) ? currentExpireTime : LocalDateTime.now();
        return base.plusDays(resolvedDuration);
    }

    public List<Map<String, Object>> packageFeatureRows(Long packageId) {
        return packagePermissionService.list(new LambdaQueryWrapper<SysPackagePermission>()
                        .eq(SysPackagePermission::getPackageId, packageId)
                        .orderByAsc(SysPackagePermission::getId))
                .stream()
                .<Map<String, Object>>map(item -> {
                    LinkedHashMap<String, Object> row = new LinkedHashMap<>();
                    row.put("id", item.getId());
                    row.put("featureCode", safe(item.getFeatureCode()));
                    row.put("featureName", safe(item.getFeatureName()));
                    row.put("enabled", Boolean.TRUE.equals(item.getEnabled()));
                    row.put("quotaLimit", item.getQuotaLimit() == null ? 0 : item.getQuotaLimit());
                    row.put("remark", safe(item.getRemark()));
                    return row;
                })
                .toList();
    }

    public static LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().replace("T", " ");
        return normalized.length() == 10
                ? LocalDateTime.parse(normalized + " 00:00:00", DATE_TIME_FORMATTER)
                : LocalDateTime.parse(normalized, DATE_TIME_FORMATTER);
    }

    private SysTenant tenantByTenantId(Long tenantId) {
        if (tenantId == null || tenantId <= 0) {
            return null;
        }
        return TenantContext.callWithoutTenant(() -> tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getTenantId, tenantId)
                .last("limit 1")));
    }

    public static String format(LocalDateTime value) {
        return value == null ? "" : value.format(DATE_TIME_FORMATTER);
    }

    private static int number(Integer value, int fallback) {
        return value == null ? fallback : value;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
