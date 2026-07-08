package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CompensationTaskResponse {

    private String taskId;
    private String bizNo;
    private OpType opType;
    private String channelCode;
    private String channelTraceNo;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime nextQueryTime;
    private int retryCount;
    private int maxRetry;
    private CompensationTaskStatus status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
