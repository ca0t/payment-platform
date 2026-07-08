package com.pay.open.admin.dto.request;

import com.pay.domain.enums.status.PluginScanStatus;
import lombok.Data;

@Data
public class PluginScanHistoryQuery {

    private int page = 1;

    private int pageSize = 20;

    private PluginScanStatus status;

    private String keyword;
}
