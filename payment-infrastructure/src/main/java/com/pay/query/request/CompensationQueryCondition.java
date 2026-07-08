package com.pay.query.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CompensationQueryCondition {

    private CompensationTaskStatus status;
    private OpType opType;
    private String channelCode;
    private String bizNo;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endTime;
}
