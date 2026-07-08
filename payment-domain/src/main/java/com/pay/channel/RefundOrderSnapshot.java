package com.pay.channel;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 退款订单快照。
 * 只暴露适配器可能需要的稳定退款上下文字段。
 */
@Getter
@Builder
public class RefundOrderSnapshot {

    private final String refundNo;
    private final String payNo;
    private final Long refundAmount;
    private final String channelCode;
    private final String channelTraceNo;
    private final String refundReason;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
