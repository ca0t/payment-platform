package com.pay.open.command.payout.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.util.Map;

/**
 * 发起代付请求。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiInitiatePayoutRequest {
    /**
     * 业务订单号。
     */
    private String bizOrderNo;
    /**
     * 指定代付通道编码。
     */
    private String channelCode;
    /**
     * 用户 ID。
     */
    private Long userId;
    /**
     * 代付金额，单位分。
     */
    @NotNull
    @Min(1)
    private Long amount;
    /**
     * 绑卡记录 ID。
     */
    private Long userCardId;
    /**
     * 后台操作人用户 ID。
     */
    private String operatorUserId;
    /**
     * 收款人证件号
     */
    private String idCardNo;
    /** 银行预留手机号 */
    private String mobile;
    /** 用户ip */
    private String clientIp;
    /** 异步通知地址 */
    private String notifyUrl;
    //额外参数
    private Map<String, String> extra;
}
