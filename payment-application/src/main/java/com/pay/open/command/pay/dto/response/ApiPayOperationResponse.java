package com.pay.open.command.pay.dto.response;

import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.PayNextAction;
import lombok.Data;

/**
 * 支付操作响应。
 */
@Data
public class ApiPayOperationResponse {
    /**
     * 支付流水号。
     */
    private String payNo;
    /**
     * 当前支付状态。
     */
    private ChannelResult.Status status;
    /**
     * 前端下一步应执行的支付动作。
     */
    private PayNextAction nextAction;
    /**
     * 收银台跳转地址。
     */
    private String redirectUrl;
    /**
     * JSAPI 场景参数。
     */
    private String jsApiParams;
    /**
     * 展示给调用方的结果说明。
     */
    private String message;
    /**
     * 是否为强制扣款。
     */
    private boolean forceDeduct;
}
