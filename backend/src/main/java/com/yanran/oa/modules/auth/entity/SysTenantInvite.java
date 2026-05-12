package com.yanran.oa.modules.auth.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_tenant_invite")
public class SysTenantInvite {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long tenantId;

    private String mobile;

    private String realName;

    private Long deptId;

    private String roleIds;

    private String inviteCode;

    private String status;

    private Long invitedBy;

    private String invitedByName;

    private Long acceptedUserId;

    private LocalDateTime acceptedTime;

    private LocalDateTime expireTime;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
