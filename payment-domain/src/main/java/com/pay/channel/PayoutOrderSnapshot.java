package com.pay.channel;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 代付订单快照。
 * 只暴露适配器可能需要的稳定代付上下文字段。
 */
@Getter
@Builder
public class PayoutOrderSnapshot {

    private final String payoutNo;
    private final String bizOrderNo;
    private final Integer attemptNo;
    private final Long userId;
    private final Long bankCardId;
    private final Long amount;
    private final String channelCode;
    private final String channelTraceNo;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
