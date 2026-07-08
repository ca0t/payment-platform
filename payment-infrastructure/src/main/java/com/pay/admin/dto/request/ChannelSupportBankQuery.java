package com.pay.admin.dto.request;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class ChannelSupportBankQuery extends PageQuery {

    private String channelCode;

    private String keyword;
}
