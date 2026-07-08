package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class RefundOrderDetailResponse {
    private String refundNo;
    private String payNo;
    private Long refundAmount;
    private String channelCode;
    private ChannelResult.Status status;
    private String channelTraceNo;
    private String refundReason;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;

    private List<OrderOpLogItemResponse> opLogs;
}
