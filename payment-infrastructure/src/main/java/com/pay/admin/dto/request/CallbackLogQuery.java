package com.pay.admin.dto.request;

import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
public class CallbackLogQuery extends PageQuery {
    private String        channelCode;
    private String        channelTraceNo;
    private String        parseStatus;   // SUCCESS / SIGN_FAIL / PARSE_ERROR
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime beginTime;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endTime;
}
