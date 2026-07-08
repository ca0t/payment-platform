package com.pay.service.merchant.command;

import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
public class MerchantQueryTransferCmd extends MerchantBaseCmd{
    private String requestNo;
}
