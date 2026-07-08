package com.pay.admin.dto.request;

import com.pay.channel.ChannelResult;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class RefundOrderQuery extends PageQuery {
    private String refundNo;
    private String payNo;
    private String channelCode;
    private ChannelResult.Status status;
    private String channelTraceNo;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime beginTime;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;
}
