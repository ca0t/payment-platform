package com.pay.admin.dto.request;

import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.PayNextAction;
import com.pay.domain.enums.mode.PaySource;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class PayOrderQuery extends PageQuery {
    private String        payNo;
    private String        bizOrderNo;
    private String        bizBillNo;
    private String        channelCode;
    private PaySource     paySource;
    private ChannelResult.Status status;
    private PayNextAction action;
    private String        channelTraceNo;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime beginTime;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;
}
