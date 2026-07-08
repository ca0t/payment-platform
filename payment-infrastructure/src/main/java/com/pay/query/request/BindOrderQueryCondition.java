package com.pay.query.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.mode.BindMode;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class BindOrderQueryCondition {

    private String bindOrderNo;
    private Long userId;
    private String channelCode;
    private BindMode bindMode;
    private ChannelResult.Status status;
    private BindNextAction action;
    private String channelTraceNo;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
