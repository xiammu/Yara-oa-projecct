package com.yanran.oa.modules.workflow.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("wf_form_record")
public class WfFormRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long formId;
    private Long processId;
    private Long processInstanceId;
    private String title;
    private String bizType;
    private String status;
    private String schemaJson;
    private String dataJson;
    private Long createdBy;
    private String createdByName;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
