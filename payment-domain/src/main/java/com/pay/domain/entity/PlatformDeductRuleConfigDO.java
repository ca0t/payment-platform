package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 扣款规则配置 DO，定义通道级日/月限额和失败阈值。
 */
@Data
@TableName("platform_deduct_rule_config")
public class PlatformDeductRuleConfigDO {
    /**
     * 通道编码
     */
    @TableId(type = IdType.INPUT)
    private String channelCode;
    /**
     * 日扣款次数上限
     */
    private Integer dailyLimit;
    /**
     * 日失败次数上限
     */
    private Integer dailyFailLimit;
    /**
     * 月扣款次数上限
     */
    private Integer monthlyLimit;
    /**
     * 月失败次数上限
     */
    private Integer monthlyFailLimit;
    /**
     * 是否支持强制扣款
     */
    private Boolean supportForceDeduct;
    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
