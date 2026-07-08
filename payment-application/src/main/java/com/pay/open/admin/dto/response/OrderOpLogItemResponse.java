package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class OrderOpLogItemResponse {
    private Long          id;
    private String        bizNo;
    private String        channelCode;
    private OpLogType     opType;
    private OpLogSourceMode reqSource;
    private ChannelResult.Status resultStatus;
    private String        failCode;
    private String        failMsg;
    private Integer       durationMs;
    private String        traceId;
    private String        bizRequest;
    private String        channelRequest;
    private String        channelResponse;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
