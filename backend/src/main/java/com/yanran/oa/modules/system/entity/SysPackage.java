package com.yanran.oa.modules.system.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sys_package")
public class SysPackage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;
    private String name;
    private String packageType;
    private BigDecimal price;
    private Integer durationDays;
    private Boolean trialPackage;
    private String description;
    private Integer sort;
    private Boolean enabled;
    private Integer maxUserCount;
    private Integer maxRoleCount;
    private Integer maxFormCount;
    private Integer maxProcessCount;
    private Integer maxProjectCount;
    private Boolean approvalCenterEnabled;
    private Boolean projectEnabled;
    private Boolean operationAuditEnabled;
    private Boolean threeMemberSeparationEnabled;
    private Boolean privilegeGuardEnabled;
    private String cryptoMode;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
