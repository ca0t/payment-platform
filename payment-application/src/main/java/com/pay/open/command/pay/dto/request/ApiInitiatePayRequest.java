package com.pay.open.command.pay.dto.request;

import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PaySource;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.util.Map;

/**
 * 发起支付请求。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiInitiatePayRequest {
    /**
     * 宿主侧本次支付动作的唯一号。
     * 同一账单每次部分支付传不同值，用于幂等控制。
     * 不传则退化为以 bizBillNo 做幂等（兼容一单一付场景）。
     */
    private String bizPayNo;
    /**
     * 业务订单号。
     */
    private String bizOrderNo;
    /**
     * 业务账单号。
     */
    private String bizBillNo;
    /**
     * 账单类型。
     */
    private String billType;
    /**
     * 账单总金额，单位分。
     */
    private Long totalBillAmount;
    /**
     * 本次支付金额，单位分。
     */
    @NotNull
    @Min(1)
    private Long amount;
    /**
     * 指定支付通道编码。
     */
    private String channelCode;
    /**
     * 支付方式编码。
     */
    private PayMode payMode;
    /**
     * 支付发起来源。
     */
    private PaySource paySource;
    /**
     * 用户绑卡记录 ID。
     */
    private Long userCardId;
    /**
     * 用户 ID。
     */
    private Long userId;
    /**
     * 异步通知地址。
     */
    private String notifyUrl;
    /**
     * 订单标题。
     */
    private String subject;
    /**
     * 是否处于微信环境。
     */
    private Boolean wechatEnv;
    /**
     * 是否处于支付宝环境。
     */
    private Boolean alipayEnv;
    /**
     * 是否启用快捷支付。
     */
    private Boolean quickPayEnabled;
    /**
     * 是否强制扣款。
     */
    private Boolean forceDeduct;
    /**
     * 宿主侧传入的操作人 ID。
     */
    private String operatorUserId;
    /**
     * 支付备注。
     */
    private String remark;
    /** 用户ip */
    private String clientIp;
    //额外参数
    private Map<String, String> extra;
}
