package com.yanran.oa.modules.workflow.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("wf_process_instance")
public class WfProcessInstance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long processId;
    private Long formId;
    private Long formRecordId;
    private String serialNo;
    private String title;
    private String bizType;
    private String status;
    private String currentNodeKey;
    private String currentNodeName;
    private Long starterId;
    private String starterName;
    private LocalDateTime startTime;
    private LocalDateTime finishTime;
    private String formSchemaJson;
    private String processDesignJson;
    private String dataJson;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
