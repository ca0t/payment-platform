package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 绑卡组 DO，记录同一份规则快照下的一次完整执行过程。
 */
@Data
@TableName("platform_bind_group")
public class PlatformBindGroupDO {

    /**
     * 绑卡组号
     */
    @TableId(value = "group_no", type = IdType.INPUT)
    private String groupNo;

    /**
     * 用户 ID
     */
    private Long userId;

    /**
     * 银行卡号密文
     */
    private String bankCardNoEnc;

    /**
     * 脱敏银行卡号
     */
    private String bankCardNoMask;

    /**
     * 银行名称
     */
    private String bankName;

    /**
     * 支行名称
     */
    private String bankBranchName;

    /**
     * 银行简称
     */
    private String bankShortName;

    /**
     * 各通道银行编码快照
     */
    private String bankCodeSnapshot;

    /**
     * 预留手机号
     */
    private String mobile;

    /**
     * 持卡人姓名
     */
    private String userName;

    /**
     * 身份证号密文
     */
    private String idCardNoEnc;

    /**
     * 卡类型
     */
    private String cardType;

    /**
     * 换绑来源组号
     */
    private String changeGroupNo;

    /**
     * 路由通道快照，逗号分隔
     */
    private String routeSnapshot;

    /**
     * 路由总通道数
     */
    private Integer totalChannels;

    /**
     * 已尝试通道数
     */
    private Integer triedChannels;

    /**
     * 绑卡成功通道数
     */
    private Integer successChannels;

    /**
     * 当前阻塞绑卡组继续推进的子单号。
     * 仅当绑卡组处于待短信确认、待跳转返回、待异步通知等“等待外部继续”的状态时才有值。
     * 成功/失败后会清空，因为这两个字段表达的是“当前挂起点”，不是“最近一次执行到的子单”。
     */
    private String currentBindOrderNo;

    /**
     * 与 currentBindOrderNo 配套，表示当前挂起点所在通道。
     * 用于前端展示“当前通道”、补偿定位和人工排障，不承载执行历史语义。
     */
    private String currentChannelCode;

    /**
     * 组状态
     */
    private ChannelResult.Status status;

    /**
     * 组失败原因
     */
    private String failReason;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
