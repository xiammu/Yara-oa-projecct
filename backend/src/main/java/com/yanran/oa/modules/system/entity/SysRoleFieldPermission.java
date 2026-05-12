package com.yanran.oa.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("sys_role_field_permission")
public class SysRoleFieldPermission {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long roleId;
    private String moduleCode;
    private String fieldKey;
    private Boolean visible;
    private Boolean editable;
}
