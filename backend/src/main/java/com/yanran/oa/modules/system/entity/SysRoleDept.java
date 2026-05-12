package com.yanran.oa.modules.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName(value = "sys_role_dept", autoResultMap = true)
public class SysRoleDept {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField(value = "tenant_id", typeHandler = com.yanran.oa.common.mybatis.TenantIdCharTypeHandler.class)
    private Long tenantId;
    private Long roleId;
    private Long deptId;
}
