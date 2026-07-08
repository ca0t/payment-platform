package com.pay.open.command.merchant.dto.balance;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * ApiMerchantBalanceResponse
 *
 * @author wangyi.
 * @date 2026/5/12 09:47
 */

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApiMerchantQueryBalanceResponse {

	/**
	 * 总余额
	 */
	private Long totalBalance;

	/**
	 * 可用余额
	 */
	private Long availableBalance;

	/**
	 * 冻结余额
	 */
	private Long frozenBalance;

	/**
	 * 在途余额
	 */
	private Long pendingBalance;

	/**
	 * 待结算余额
	 */
	private Long unsettledBalance;

	/**
	 * 可提现余额
	 */
	private Long withdrawableBalance;

	/**
	 * 提现处理中金额
	 */
	private Long withdrawingAmount;

	/**
	 * 保证金
	 */
	private Long securityDeposit;

	/**
	 * 备付金
	 */
	private Long provisionFund;

	/**
	 * 风险准备金
	 */
	private Long riskReserve;

	/**
	 * 待分账金额
	 */
	private Long pendingSplitAmount;

	/**
	 * 分账冻结金额
	 */
	private Long splitFrozenAmount;

	/**
	 * 退款冻结金额
	 */
	private Long refundHoldAmount;

	/**
	 * 授信额度
	 */
	private Long creditLimit;

	/**
	 * 透支额度
	 */
	private Long overdraftLimit;

	/**
	 * 欠款余额
	 */
	private Long outstandingBalance;

	/**
	 * 累计收入
	 */
	private Long totalIncome;

	/**
	 * 累计支出
	 */
	private Long totalExpense;

	/**
	 * 已结算金额
	 */
	private Long settledAmount;

	/**
	 * 已提现金额
	 */
	private Long withdrawnAmount;

	/**
	 * 手续费余额
	 */
	private Long feeBalance;

	/**
	 * 营销余额
	 */
	private Long promotionBalance;

	/**
	 * 代金券余额
	 */
	private Long voucherBalance;

}
