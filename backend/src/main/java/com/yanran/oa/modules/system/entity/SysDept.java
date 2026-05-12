package com.yanran.oa.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "sys_dept", autoResultMap = true)
public class SysDept {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField(value = "tenant_id", typeHandler = com.yanran.oa.common.mybatis.TenantIdCharTypeHandler.class)
    private Long tenantId;
    private Long parentId;
    private String orgCategory;
    private String orgType;
    private String name;
    private Long leaderUserId;
    private String externalContactName;
    private String externalContactPhone;
    private String creditCode;
    private String qualificationLevel;
    private Integer sort;
    private Boolean enabled;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
