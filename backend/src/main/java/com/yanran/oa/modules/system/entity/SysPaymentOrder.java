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
@TableName("sys_payment_order")
public class SysPaymentOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long packageId;
    private String packageCode;
    private String packageName;
    private String orderNo;
    private String orderType;
    private String orderStatus;
    private BigDecimal amount;
    private Integer durationDays;
    private LocalDateTime currentExpireTime;
    private LocalDateTime targetExpireTime;
    private String payChannel;
    private LocalDateTime paidTime;
    private String externalTradeNo;
    private String remark;
    private Long createBy;
    private String createByName;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
