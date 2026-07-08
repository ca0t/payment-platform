package com.pay.open.command.payout.dto.response;

import com.pay.channel.ChannelResult;
import lombok.Data;

/**
 * 代付操作响应。
 */
@Data
public class ApiPayoutOperationResponse {
    /**
     * 通道失败码或标准状态码。
     */
    private String code;
    /**
     * 代付单号。
     */
    private String payoutNo;
    /**
     * 业务代付单号。
     */
    private String bizOrderNo;
    /**
     * 当前代付状态。
     */
    private ChannelResult.Status status;
    /**
     * 前端下一步应执行的操作。
     */
    private ChannelResult.Action nextAction;
    /**
     * 当前代付通道。
     */
    private String channelCode;
    /**
     * 三方渠道流水号。
     */
    private String channelTraceNo;
    /**
     * 展示给调用方的结果说明。
     */
    private String message;
}
