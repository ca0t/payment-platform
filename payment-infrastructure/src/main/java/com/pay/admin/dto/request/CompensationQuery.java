package com.pay.admin.dto.request;

import com.pay.domain.enums.status.CompensationTaskStatus;
import com.pay.domain.enums.type.OpType;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class CompensationQuery extends PageQuery {
    private CompensationTaskStatus status;
    private OpType opType;
    private String        channelCode;
    private String        bizNo;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime beginTime;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;
}
