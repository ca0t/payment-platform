package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class RouteConfigResponse {
    private String        billType;
    private String        billTypeDesc;
    private List<String>  channelCodes;
    private String        updatedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
