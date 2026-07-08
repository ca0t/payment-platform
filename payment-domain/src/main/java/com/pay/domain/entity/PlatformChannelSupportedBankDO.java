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
 * 通道支持银行配置 DO，描述某通道可用的银行与支持类型。
 */
@Data
@TableName("platform_channel_supported_bank")
public class PlatformChannelSupportedBankDO {

    /**
     * 自增主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 通道编码
     */
    private String channelCode;

    /**
     * 银行名称
     */
    private String bankName;

    /**
     * 支行名称
     */
    private String bankBranchName;

    /**
     * 银行编码
     */
    private String bankCode;

    /**
     * 银行简称
     */
    private String bankShortName;

    /**
     * 银行卡编码
     */
    private String bankCardCode;

    /**
     * 银联号
     */
    private String bankCardCnaps;

    /**
     * 支持类型
     */
    private String supportType;

    /**
     * 状态，1 表示启用
     */
    private Integer status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
