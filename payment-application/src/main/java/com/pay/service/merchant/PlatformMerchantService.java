package com.pay.service.merchant;


import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelResult;
import com.pay.channel.merchant.MerchantRequest;
import com.pay.channel.merchant.request.MerchantRechargeRequest;
import com.pay.channel.merchant.request.MerchantRegisterRequest;
import com.pay.channel.merchant.request.MerchantTransferRequest;
import com.pay.channel.merchant.request.MerchantWithdrawRequest;
import com.pay.channel.merchant.result.MerchantResult;
import com.pay.domain.enums.type.OpLogType;
import com.pay.service.merchant.command.*;
import com.pay.service.support.PlatformBaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * 商户侧通道能力应用服务。
 *
 * <p>职责：
 * <ul>
 *   <li>统一封装商户余额、信息、充值、转账、提现等管理类能力。</li>
 *   <li>复用基础执行模板和操作日志，保持与交易链路同样的审计粒度。</li>
 *   <li>将不同命令对象转换为通道适配器识别的 {@link MerchantRequest}。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformMerchantService extends PlatformBaseService {
	private final ChannelRegistry channelRegistry;

	/**
	 * 查询商户余额和商户信息。
	 *
	 * @param cmd 商户查询命令
	 * @return 聚合后的商户查询结果
	 */
	public MerchantResult query(MerchantQueryCmd cmd) {
		long logId = saveLog(buildRequestId(), OpLogType.MERCHANT_INFO_QUERY, cmd.getChannelCode(), cmd, cmd.getOperatorUserId());
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(cmd.getChannelCode());
		MerchantRequest request = buildBaseRequest(cmd, logId, ac);
		ChannelResult balanceResult = execute(logId, () -> ac.getAdapter().merchantBalance(request));
		ChannelResult infoResult = execute(logId, () -> ac.getAdapter().merchantInfo(request));
		return MerchantResult.builder()
				.balance(balanceResult == null || balanceResult.getMerchantResult() == null ? null : balanceResult.getMerchantResult().getBalance())
				.info(infoResult == null || infoResult.getMerchantResult() == null ? null : infoResult.getMerchantResult().getInfo())
				.build();
	}

	/**
	 * 查询商户信息。
	 *
	 * @param cmd 商户信息查询命令
	 * @return 通道标准结果
	 */
	public ChannelResult info(MerchantInfoCmd cmd) {
		return executeMerchant(OpLogType.MERCHANT_INFO_QUERY, cmd, null, null, null, null,
				req -> channelRegistry.get(cmd.getChannelCode()).getAdapter().merchantInfo(req));
	}

	/**
	 * 商户注册。
	 *
	 * @param cmd 商户注册命令
	 * @return 通道标准结果
	 */
	public ChannelResult register(MerchantRegisterCmd cmd) {
		MerchantRegisterRequest registerRequest = MerchantRegisterRequest.builder()
				.merchantName(cmd.getMerchantName())
				.merchantShortName(cmd.getMerchantShortName())
				.merchantType(cmd.getMerchantType())
				.merchantCreditCode(cmd.getMerchantCreditCode())
				.merchantAddress(cmd.getMerchantAddress())
				.businessScope(cmd.getBusinessScope())
				.industryCode(cmd.getIndustryCode())
				.businessLicenseUrl(cmd.getBusinessLicenseUrl())
				.organizationCode(cmd.getOrganizationCode())
				.taxpayerId(cmd.getTaxpayerId())
				.legalName(cmd.getLegalName())
				.legalCardType(cmd.getLegalCardType())
				.legalCardId(cmd.getLegalCardId())
				.legalCardFrontUrl(cmd.getLegalCardFrontUrl())
				.legalCardBackUrl(cmd.getLegalCardBackUrl())
				.legalMobile(cmd.getLegalMobile())
				.legalEmail(cmd.getLegalEmail())
				.contactName(cmd.getContactName())
				.contactMobile(cmd.getContactMobile())
				.contactEmail(cmd.getContactEmail())
				.accountType(cmd.getAccountType())
				.accountName(cmd.getAccountName())
				.accountNo(cmd.getAccountNo())
				.bankName(cmd.getBankName())
				.bankCode(cmd.getBankCode())
				.bankBranchName(cmd.getBankBranchName())
				.bankBranchCode(cmd.getBankBranchCode())
				.unionPayCode(cmd.getUnionPayCode())
				.bankProvinceId(cmd.getBankProvinceId())
				.bankCityId(cmd.getBankCityId())
				.bankDistrictId(cmd.getBankDistrictId())
				.settleProofUrl(cmd.getSettleProofUrl())
				.website(cmd.getWebsite())
				.appName(cmd.getAppName())
				.appPackageName(cmd.getAppPackageName())
				.appDownloadUrl(cmd.getAppDownloadUrl())
				.servicePhone(cmd.getServicePhone())
				.productDescription(cmd.getProductDescription())
				.storeAddress(cmd.getStoreAddress())
				.operatePeriodFrom(cmd.getOperatePeriodFrom())
				.operatePeriodTo(cmd.getOperatePeriodTo())
				.settleCycle(cmd.getSettleCycle())
				.settleMode(cmd.getSettleMode())
				.minSettleAmount(cmd.getMinSettleAmount())
				.maxSettleAmount(cmd.getMaxSettleAmount())
				.payRate(cmd.getPayRate())
				.withdrawRate(cmd.getWithdrawRate())
				.dailyMaxAmount(cmd.getDailyMaxAmount())
				.singleMinAmount(cmd.getSingleMinAmount())
				.singleMaxAmount(cmd.getSingleMaxAmount())
				.riskLevel(cmd.getRiskLevel())
				.platformType(cmd.getPlatformType())
				.notifyUrl(cmd.getNotifyUrl())
				.subMerchantId(cmd.getSubMerchantId())
				.parentMerchantId(cmd.getParentMerchantId())
				.qualificationUrls(cmd.getQualificationUrls())
				.contractUrl(cmd.getContractUrl())
				.doorPhotoUrl(cmd.getDoorPhotoUrl())
				.clearingCertUrl(cmd.getClearingCertUrl())
				.extra(cmd.getExtra() == null ? null : new java.util.HashMap<>(cmd.getExtra()))
				.build();
		return executeMerchant(OpLogType.MERCHANT_REGISTER_INIT, cmd, null, null, null, registerRequest,
				req -> channelRegistry.get(cmd.getChannelCode()).getAdapter().merchantRegister(req));
	}

	/**
	 * 查询商户余额。
	 *
	 * @param cmd 商户余额查询命令
	 * @return 通道标准结果
	 */
	public ChannelResult balance(MerchantBalanceCmd cmd) {
		return executeMerchant(OpLogType.MERCHANT_BALANCE_QUERY, cmd, null, null, null, null,
				req -> channelRegistry.get(cmd.getChannelCode()).getAdapter().merchantBalance(req));
	}

	/**
	 * 发起商户充值。
	 *
	 * @param cmd 商户充值命令
	 * @return 通道标准结果
	 */
	public ChannelResult recharge(MerchantRechargeCmd cmd) {
		MerchantRechargeRequest rechargeRequest = MerchantRechargeRequest.builder()
				.requestNo(cmd.getRequestNo())
				.amount(cmd.getAmount())
				.accountNo(cmd.getAccountNo())
				.accountName(cmd.getAccountName())
				.bankCardNo(cmd.getBankCardNo())
				.bankName(cmd.getBankName())
				.bankCode(cmd.getBankCode())
				.bankCnaps(cmd.getBankCnaps())
				.remark(cmd.getRemark())
				.build();
		return executeMerchant(OpLogType.MERCHANT_RECHARGE_INIT, cmd, rechargeRequest, null, null, null,
				req -> channelRegistry.get(cmd.getChannelCode()).getAdapter().merchantRecharge(req));
	}

	/**
	 * 发起商户转账。
	 *
	 * @param cmd 商户转账命令
	 * @return 通道标准结果
	 */
	public ChannelResult transfer(MerchantTransferCmd cmd) {
		MerchantTransferRequest transferRequest = MerchantTransferRequest.builder()
				.requestNo(cmd.getRequestNo())
				.amount(cmd.getAmount())
				.targetMerchantId(cmd.getTargetMerchantId())
				.targetAccountNo(cmd.getTargetAccountNo())
				.targetAccountName(cmd.getTargetAccountName())
				.bankCardNo(cmd.getBankCardNo())
				.bankName(cmd.getBankName())
				.bankCode(cmd.getBankCode())
				.bankCnaps(cmd.getBankCnaps())
				.mobile(cmd.getMobile())
				.idCardNo(cmd.getIdCardNo())
				.remark(cmd.getRemark())
				.build();
		return executeMerchant(OpLogType.MERCHANT_TRANSFER_INIT, cmd, null, transferRequest, null, null,
				req -> channelRegistry.get(cmd.getChannelCode()).getAdapter().merchantTransfer(req));
	}

	/**
	 * 主动查询商户转账结果。
	 *
	 * @param cmd 商户转账命令
	 * @return 通道标准结果
	 */
	public ChannelResult queryTransfer(MerchantQueryTransferCmd cmd) {
		MerchantTransferRequest transferRequest = MerchantTransferRequest.builder()
				.requestNo(cmd.getRequestNo())
				.build();
		MerchantRequest request = MerchantRequest.builder().channelCode(cmd.getChannelCode()).clientIp(cmd.getClientIp()).transferRequest(transferRequest).build();
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(cmd.getChannelCode());
		return ac.getAdapter().queryMerchantTransfer(request);
	}

	/**
	 * 发起商户提现。
	 *
	 * @param cmd 商户提现命令
	 * @return 通道标准结果
	 */
	public ChannelResult withdraw(MerchantWithdrawCmd cmd) {
		MerchantWithdrawRequest withdrawRequest = MerchantWithdrawRequest.builder()
				.requestNo(cmd.getRequestNo())
				.amount(cmd.getAmount())
				.bankCardNo(cmd.getBankCardNo())
				.bankName(cmd.getBankName())
				.bankCode(cmd.getBankCode())
				.bankCnaps(cmd.getBankCnaps())
				.accountName(cmd.getAccountName())
				.mobile(cmd.getMobile())
				.idCardNo(cmd.getIdCardNo())
				.remark(cmd.getRemark())
				.build();
		return executeMerchant(OpLogType.MERCHANT_WITHDRAW_INIT, cmd, null, null, withdrawRequest, null,
				req -> channelRegistry.get(cmd.getChannelCode()).getAdapter().merchantWithdraw(req));
	}

	/**
	 * 统一执行商户类操作。
	 *
	 * @param opLogType 日志操作类型
	 * @param cmd 商户基础命令
	 * @param rechargeRequest 充值扩展参数
	 * @param transferRequest 转账扩展参数
	 * @param withdrawRequest 提现扩展参数
	 * @param registerRequest 注册扩展参数
	 * @param invoker 实际适配器调用
	 * @return 通道标准结果
	 */
	private ChannelResult executeMerchant(OpLogType opLogType,
	                                      MerchantBaseCmd cmd,
	                                      MerchantRechargeRequest rechargeRequest,
	                                      MerchantTransferRequest transferRequest,
	                                      MerchantWithdrawRequest withdrawRequest,
	                                      MerchantRegisterRequest registerRequest,
	                                      MerchantActionInvoker invoker) {
		long logId = saveLog(buildRequestId(), opLogType, cmd.getChannelCode(), cmd, cmd.getOperatorUserId());
		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(cmd.getChannelCode());
		MerchantRequest request = buildBaseRequest(cmd, logId, ac).toBuilder()
				.rechargeRequest(rechargeRequest)
				.transferRequest(transferRequest)
				.withdrawRequest(withdrawRequest)
				.registerRequest(registerRequest)
				.build();
		return execute(logId, () -> invoker.invoke(request));
	}

	/**
	 * 构造商户能力通用请求体。
	 *
	 * @param cmd 商户基础命令
	 * @param logId 操作日志主键
	 * @param ac 通道适配器和配置
	 * @return 通道商户请求
	 */
	private MerchantRequest buildBaseRequest(MerchantBaseCmd cmd, long logId, ChannelRegistry.AdapterWithConfig ac) {
		return MerchantRequest.builder()
				.requestId(buildRequestId())
				.channelCode(cmd.getChannelCode())
				.logId(logId)
				.clientIp(cmd.getClientIp())
				.config(ac.getConfig())
				.extra(cmd.getExtra())
				.build();
	}

	/**
	 * 生成一次商户能力调用的唯一请求号。
	 *
	 * @return 去掉中划线的 UUID
	 */
	private String buildRequestId() {
		return UUID.randomUUID().toString().replace("-", "");
	}

	/**
	 * 商户类动作执行器。
	 */
	private interface MerchantActionInvoker {
		ChannelResult invoke(MerchantRequest request);
	}
}
