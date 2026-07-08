package com.pay.admin.dto.request;

import com.pay.channel.ChannelResult;
import com.pay.domain.enums.mode.BindMode;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class BindGroupFlowQuery extends PageQuery {
    private String groupNo;
    private Long userId;
    private BindMode bindMode;
    private ChannelResult.Status status;
    private String currentChannelCode;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime beginTime;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;
}
