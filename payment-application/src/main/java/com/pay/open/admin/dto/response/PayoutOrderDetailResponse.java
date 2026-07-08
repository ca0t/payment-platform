package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class PayoutOrderDetailResponse {
    private String payoutNo;
    private String bizOrderNo;
    private Integer attemptNo;
    private Long userId;
    private Long bankCardId;
    private String bankCardNoEnc;
    private Long amount;
    private String channelCode;
    private ChannelResult.Status status;
    private String channelTraceNo;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime settledAt;

    private String failCode;

    private String failMsg;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    private List<OrderOpLogItemResponse> opLogs;
}
