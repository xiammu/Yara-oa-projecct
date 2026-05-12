package com.yanran.oa.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "sys_tenant", autoResultMap = true)
public class SysTenant {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField(value = "tenant_id", typeHandler = com.yanran.oa.common.mybatis.TenantIdCharTypeHandler.class)
    private Long tenantId;
    private String name;
    private String code;
    private String contactName;
    private String contactMobile;
    private Long currentPackageId;
    private String packageCode;
    private String packageName;
    private String packageStatus;
    private Integer maxUserCount;
    private Integer maxRoleCount;
    private Integer maxFormCount;
    private Integer maxProcessCount;
    private Integer maxProjectCount;
    private Boolean approvalCenterEnabled;
    private Boolean projectEnabled;
    private Boolean operationAuditEnabled;
    private Boolean threeMemberSeparationEnabled;
    private Boolean privilegeGuardEnabled;
    private String cryptoMode;
    private Boolean menuPermissionConfigured;
    private LocalDateTime trialStartTime;
    private LocalDateTime trialEndTime;
    private LocalDateTime expireTime;
    private LocalDateTime lastPaidTime;
    private Boolean enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
