package com.yanran.oa.common.mybatis;

import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import com.yanran.oa.common.tenant.TenantContext;
import com.yanran.oa.modules.system.support.AccessControlService;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;

/**
 * MyBatis-Plus 租户处理器：在 SQL 中自动拼接 tenant_id = ?
 */
public class TenantMybatisHandler implements TenantLineHandler {

    @Override
    public Expression getTenantId() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            tenantId = AccessControlService.DEFAULT_PLATFORM_TENANT_ID;
        }
        return new LongValue(tenantId);
    }

    @Override
    public String getTenantIdColumn() {
        return "tenant_id";
    }

    @Override
    public boolean ignoreTable(String tableName) {
        if (TenantContext.isIgnoreTenant()) {
            return true;
        }
        // 一些全局配置/字典表可在此忽略
        return "sys_tenant".equalsIgnoreCase(tableName)
                || "sys_menu".equalsIgnoreCase(tableName)
                || "sys_option".equalsIgnoreCase(tableName)
                || "sys_package".equalsIgnoreCase(tableName)
                || "sys_package_permission".equalsIgnoreCase(tableName);
    }
}
