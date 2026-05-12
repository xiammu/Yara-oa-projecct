package com.yanran.oa.modules.system.support;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.entity.SysTenant;
import com.yanran.oa.modules.system.service.SysTenantService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TenantDefaultRoleInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(TenantDefaultRoleInitializer.class);

    private final SysTenantService tenantService;
    private final TenantDefaultRoleService tenantDefaultRoleService;

    public TenantDefaultRoleInitializer(
            SysTenantService tenantService,
            TenantDefaultRoleService tenantDefaultRoleService
    ) {
        this.tenantService = tenantService;
        this.tenantDefaultRoleService = tenantDefaultRoleService;
    }

    @Override
    public void run(ApplicationArguments args) {
        TenantContext.runWithoutTenant(() -> {
            List<Long> tenantIds = tenantService.list(new LambdaQueryWrapper<SysTenant>()
                            .gt(SysTenant::getId, AccessControlService.DEFAULT_PLATFORM_TENANT_ID)
                            .orderByAsc(SysTenant::getId))
                    .stream()
                    .map(SysTenant::getId)
                    .toList();
            for (Long tenantId : tenantIds) {
                try {
                    tenantDefaultRoleService.ensureDefaultRoles(tenantId);
                } catch (Exception exception) {
                    log.error("repair tenant default roles failed, tenantId={}", tenantId, exception);
                }
            }
            if (!tenantIds.isEmpty()) {
                log.info("tenant default roles repaired for {} business tenants", tenantIds.size());
            }
        });
    }
}
