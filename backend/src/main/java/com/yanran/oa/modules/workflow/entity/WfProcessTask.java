package com.yanran.oa.modules.workflow.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("wf_process_task")
public class WfProcessTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long instanceId;
    private Long processId;
    private String nodeKey;
    private String nodeName;
    private String assigneeType;
    private Long assigneeUserId;
    private String assigneeUserName;
    private Long assigneeRoleId;
    private String assigneeRoleName;
    private String status;
    private String action;
    private String comment;
    private Long handledBy;
    private String handledByName;
    private LocalDateTime handledTime;
    private Integer sort;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
