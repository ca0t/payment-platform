package com.pay.query.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class OpLogQueryCondition {

    private String bizNo;
    private String channelCode;
    private OpLogType opType;
    private OpLogSourceMode reqSource;
    private String traceId;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
