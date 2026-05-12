package com.yanran.oa.modules.workflow.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("wf_approval_config")
public class WfApprovalConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String code;
    private String description;
    private String moduleCode;
    private Long formId;
    private Long processId;
    private String relatedFormIdsJson;
    private Boolean enabled;
    private String visibleRoleIdsJson;
    private String visibleScopeJson;
    private String manageScopeJson;
    private String fieldPermissionJson;
    private String submitScopeJson;
    private String editScopeJson;
    private Integer sort;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
