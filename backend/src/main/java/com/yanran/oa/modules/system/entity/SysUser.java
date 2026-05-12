package com.yanran.oa.modules.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统用户（统一用户体系基础表）。
 */
@Data
@TableName(value = "sys_user", autoResultMap = true)
public class SysUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField(value = "tenant_id", typeHandler = com.yanran.oa.common.mybatis.TenantIdCharTypeHandler.class)
    private Long tenantId;

    private String username;

    private String realName;

    private String password;

    private String mobile;

    /**
     * 手机号主账号（平台用户）ID，手机号唯一归并到该账号。
     */
    private Long mobileOwnerUserId;

    /**
     * 是否允许直接登录（账号合并后被并账号会置为 false）。
     */
    private Boolean loginEnabled;

    private String email;

    /**
     * 归档标记：1-已归档。
     */
    private Integer archived;

    private String archiveReason;

    private LocalDateTime archivedAt;

    private Long deptId;

    /**
     * 任职状态：1-在职，0-离职/停用岗位。
     */
    private Integer status;

    private Boolean enabled;

    @TableLogic
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
