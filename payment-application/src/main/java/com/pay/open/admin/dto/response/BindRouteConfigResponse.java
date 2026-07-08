package com.pay.open.admin.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.domain.enums.mode.BindMode;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class BindRouteConfigResponse {
    private String channelCode;
    private String channelName;
    private List<BindMode> supportBindModes;
    private Boolean enabled;
    private Integer sort;
    private String updatedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
