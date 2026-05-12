package com.yanran.oa.modules.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName(value = "sys_menu", autoResultMap = true)
public class SysMenu {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField(value = "tenant_id", typeHandler = com.yanran.oa.common.mybatis.TenantIdCharTypeHandler.class)
    private Long tenantId;
    private Long parentId;
    private String name;
    private String menuName;
    private String path;
    private String component;
    private String perms;
    private Integer type;
    private Integer menuType;
    private String icon;
    private Integer sort;
    private Boolean visible;
    private Boolean enabled;
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
