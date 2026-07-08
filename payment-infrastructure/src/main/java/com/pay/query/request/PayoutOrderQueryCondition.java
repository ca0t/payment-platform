package com.pay.query.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PayoutOrderQueryCondition {

    private String payoutNo;
    private String bizOrderNo;
    private String channelCode;
    private ChannelResult.Status status;
    private String channelTraceNo;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
