package com.pay.service.merchant.command;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 商户余额查询命令。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MerchantBalanceCmd extends MerchantBaseCmd {
}
