package com.yanran.oa.modules.project.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("scm_project")
public class ScmProject {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long deptId;
    private String name;
    private String shortName;
    private String code;
    private String location;
    private String customerName;
    private String projectType;
    private String region;
    private Long managerId;
    private String status;
    private String stage;
    private Integer progressPercent;
    private String riskLevel;
    private String overview;
    private BigDecimal contractAmount;
    private String constructionUnit;
    private String supervisionUnit;
    private String builderUnit;
    private LocalDate startDate;
    private LocalDate plannedEndDate;
    private LocalDate actualEndDate;
    private Integer safeDays;
    private String coverImage;
    private String relatedFormIdsJson;
    private String relatedProcessIdsJson;
    @TableLogic
    private Integer deleted;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
