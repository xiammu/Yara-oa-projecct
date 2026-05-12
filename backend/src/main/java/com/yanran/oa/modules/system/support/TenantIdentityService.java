package com.yanran.oa.modules.system.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.service.SysTenantService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

@Service
public class TenantIdentityService {
    private static final long EXTERNAL_ID_MIN = 100000L;
    private static final long EXTERNAL_ID_MAX = 999999L;
    private static final int MAX_GENERATE_ATTEMPTS = 50;
    private static final Pattern EXTERNAL_ID_PATTERN = Pattern.compile("^[1-9]\\d{5}$");

    private final SysTenantService tenantService;

    public TenantIdentityService(SysTenantService tenantService) {
        this.tenantService = tenantService;
    }

    public Long generateUniqueExternalTenantId() {
        for (int i = 0; i < MAX_GENERATE_ATTEMPTS; i++) {
            long candidate = ThreadLocalRandom.current().nextLong(EXTERNAL_ID_MIN, EXTERNAL_ID_MAX + 1);
            if (!EXTERNAL_ID_PATTERN.matcher(String.valueOf(candidate)).matches()) {
                continue;
            }
            boolean exists = TenantContext.callWithoutTenant(() -> tenantService.count(
                    new LambdaQueryWrapper<SysTenant>().eq(SysTenant::getTenantId, candidate)
            ) > 0);
            if (!exists) {
                return candidate;
            }
        }
        throw new IllegalStateException("租户编号生成失败，请重试");
    }

    public Long toInternalTenantId(Long externalTenantId) {
        if (externalTenantId == null || externalTenantId <= 0) {
            return null;
        }
        if (!isExternalTenantId(externalTenantId)) {
            return null;
        }
        SysTenant byExternal = TenantContext.callWithoutTenant(() -> tenantService.getOne(new LambdaQueryWrapper<SysTenant>()
                .eq(SysTenant::getTenantId, externalTenantId)
                .last("limit 1")));
        if (byExternal != null) {
            return byExternal.getId();
        }
        return null;
    }

    public SysTenant tenantByExternalId(Long externalTenantId) {
        Long internalTenantId = toInternalTenantId(externalTenantId);
        if (internalTenantId == null) {
            return null;
        }
        return TenantContext.callWithoutTenant(() -> tenantService.getById(internalTenantId));
    }

    public List<SysTenant> tenantsByExternalIds(Collection<Long> externalTenantIds) {
        if (externalTenantIds == null || externalTenantIds.isEmpty()) {
            return List.of();
        }
        Set<Long> validIds = externalTenantIds.stream()
                .filter(Objects::nonNull)
                .filter(this::isExternalTenantId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (validIds.isEmpty()) {
            return List.of();
        }
        return TenantContext.callWithoutTenant(() -> tenantService.list(new LambdaQueryWrapper<SysTenant>()
                .in(SysTenant::getTenantId, validIds)
                .orderByAsc(SysTenant::getTenantId)));
    }

    public Long toExternalTenantId(Long internalTenantId) {
        if (internalTenantId == null || internalTenantId <= 0) {
            return 0L;
        }
        SysTenant tenant = TenantContext.callWithoutTenant(() -> tenantService.getById(internalTenantId));
        return externalTenantIdOf(tenant);
    }

    public Long normalizeTenantIdentifier(Long tenantId) {
        if (tenantId == null || tenantId <= 0) {
            return null;
        }
        if (isExternalTenantId(tenantId)) {
            return tenantId;
        }
        SysTenant tenant = TenantContext.callWithoutTenant(() -> tenantService.getById(tenantId));
        if (tenant != null && tenant.getTenantId() != null) {
            return tenant.getTenantId();
        }
        return null;
    }

    public Long externalTenantIdOf(SysTenant tenant) {
        if (tenant == null) {
            return 0L;
        }
        Long external = tenant.getTenantId();
        if (external != null && external > 0) {
            return external;
        }
        return tenant.getId() == null ? 0L : tenant.getId();
    }

    public Map<Long, Long> internalToExternalMap(Collection<Long> internalTenantIds) {
        if (internalTenantIds == null || internalTenantIds.isEmpty()) {
            return Map.of();
        }
        Set<Long> validIds = internalTenantIds.stream()
                .filter(Objects::nonNull)
                .filter(id -> id > 0)
                .collect(Collectors.toSet());
        if (validIds.isEmpty()) {
            return Map.of();
        }
        return TenantContext.callWithoutTenant(() -> tenantService.listByIds(validIds).stream()
                .collect(Collectors.toMap(
                        SysTenant::getId,
                        this::externalTenantIdOf,
                        (left, right) -> right,
                        LinkedHashMap::new
                )));
    }

    public boolean isExternalTenantId(Long tenantId) {
        return tenantId != null && tenantId >= EXTERNAL_ID_MIN && tenantId <= EXTERNAL_ID_MAX;
    }
}
