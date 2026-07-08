package com.pay.channel;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.mode.PayMode;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 支付订单快照。
 * 只暴露适配器可能需要的稳定支付上下文字段。
 */
@Getter
@Builder
public class PayOrderSnapshot {

    private final String payNo;
    private final String bizPayNo;
    private final String bizBillNo;
    private final String bizOrderNo;
    private final Long amount;
    private final String channelCode;
    private final PayMode payMode;
    private final Long userId;
    private final Long userCardId;
    private final String channelTraceNo;
    private final String notifyUrl;
    private final String subject;
    private final String remark;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime paidAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
