package com.pay.query.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.PayNextAction;
import com.pay.domain.enums.mode.PaySource;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class PayOrderQueryCondition {

    private String payNo;
    private String bizOrderNo;
    private String bizBillNo;
    private String channelCode;
    private PaySource paySource;
    private ChannelResult.Status status;
    private PayNextAction action;
    private String channelTraceNo;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
