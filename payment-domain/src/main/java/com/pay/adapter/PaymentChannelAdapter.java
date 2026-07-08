package com.pay.adapter;

import com.pay.channel.*;
import com.pay.channel.merchant.MerchantRequest;
import com.pay.config.PlatformChannelConfig;
import com.pay.domain.enums.type.OpType;

/**
 * 支付通道适配器统一契约接口。
 * 所有通道实现必须且只能通过此接口与外界交互，三方 API 的任何私有概念不得出现在接口签名里。
 */
public interface PaymentChannelAdapter {

	/**
	 * 适配器类型标识，对应 channel_config.adapter_type。
	 * 注意：不再是 channelCode，一个 adapterType 可对应多个 channelCode。
	 * 例如：adapterType = "XINGYUN"，服务于 XINGYUN-A 和 XINGYUN-B。
	 */
	String adapterType();

	/**
	 * 适配器展示名称，默认沿用 adapterType。
	 * 插件化场景下，后台列表可直接展示该名称。
	 */
	default String adapterName() {
		return adapterType();
	}

	/**
	 * 声明该通道在给定配置下的能力，路由引擎依据此做决策。
	 *
	 * @param config 对应通道的运行时配置
	 * @return 能力声明对象
	 */
	default ChannelCapability capability(PlatformChannelConfig config) {
		if (config == null) {
			return ChannelCapability.builder().build();
		}
		return ChannelCapability.builder()
				.channelCode(config.getChannelCode())
				.supportedBindModes(config.getBindModes())
				.supportedPayModes(config.getPayModes())
				.resultModes(config.getResultModes())
				.signScheme(config.getSignScheme())
				.supportPayout(Boolean.TRUE.equals(config.getSupportPayout()))
				.supportRefund(Boolean.TRUE.equals(config.getSupportRefund()))
				.supportUnbind(Boolean.TRUE.equals(config.getSupportUnbind()))
				.supportCancel(Boolean.TRUE.equals(config.getSupportCancel()))
				.callbackTimeoutSec(config.getCallbackTimeoutSec())
				.build();
	}

	// ─── 绑卡操作 ──────────────────────────────────────────────────────────

	/**
	 * 发起绑卡。
	 * H5 模式返回跳转 URL；SMS 模式返回短信发送中；OAuth 模式返回授权链接。
	 *
	 * @param req 绑卡请求
	 * @return 通道统一结果
	 */
	default ChannelResult initiateBind(BindRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getBindOrderNo(), "", "通道未实现绑卡能力");
	}

	/**
	 * 短信绑卡：提交验证码完成授权，返回协议号/token。
	 *
	 * @param req 绑卡确认请求
	 * @return 通道统一结果
	 */
	default ChannelResult confirmBind(BindRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getBindOrderNo(), "", "通道未实现绑卡能力");
	}

	/**
	 * 解绑银行卡。
	 *
	 * @param req 解绑请求
	 * @return 通道统一结果
	 */
	default ChannelResult unbindCard(BindRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getBindOrderNo(), "", "通道未实现解绑能力");
	}

	/**
	 * 主动查询绑卡结果（补偿轮询使用）。
	 *
	 * @param req 查询请求
	 * @return 通道统一结果
	 */
	default ChannelResult queryBind(BindRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getBindOrderNo(), "", "通道未实现查询能力");
	}

	/**
	 * 获取卡 Bin 信息。
	 *
	 * @param req 查询请求
	 * @return 通道统一结果
	 */
	default ChannelResult queryCardBin(BindRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getBindOrderNo(), "", "通道未实现卡Bin能力");
	}

	// ─── 支付操作 ──────────────────────────────────────────────────────────

	/**
	 * 发起支付。
	 * req.payMode 字段决定走哪种模式，由路由引擎注入。
	 *
	 * @param req 支付请求
	 * @return 通道统一结果
	 */
	default ChannelResult initiatePay(PayRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getPayNo(), "", "通道未实现支付能力");
	}

	/**
	 * 短信支付：提交验证码触发扣款。
	 *
	 * @param req 支付确认请求
	 * @return 通道统一结果
	 */
	default ChannelResult confirmPay(PayRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getPayNo(), "", "通道未实现支付能力");
	}

	/**
	 * 主动查询支付结果。
	 *
	 * @param req 查询请求
	 * @return 通道统一结果
	 */
	default ChannelResult queryPay(PayRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getPayNo(), "", "通道未实现查询能力");
	}

	/**
	 * 取消支付。
	 * 默认返回失败并提示未实现，具体通道可按需覆盖。
	 *
	 * @param req 取消请求
	 * @return 通道统一结果
	 */
	default ChannelResult cancelPay(PayRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getPayNo(), "", "通道未实现取消能力");
	}

	// ─── 代付操作 ──────────────────────────────────────────────────────────

	/**
	 * 发起代付（打款到用户银行卡）。
	 *
	 * @param req 代付请求
	 * @return 通道统一结果
	 */
	default ChannelResult initiatePayout(PayoutRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getPayoutNo(), "", "通道未实现代付能力");
	}

	/**
	 * 查询代付结果。
	 *
	 * @param req 查询请求
	 * @return 通道统一结果
	 */
	default ChannelResult queryPayout(PayoutRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getPayoutNo(), "", "通道未实现查询能力");
	}

	// ─── 退款操作 ──────────────────────────────────────────────────────────

	/**
	 * 发起退款。
	 *
	 * @param req 退款请求
	 * @return 通道统一结果
	 */
	default ChannelResult initiateRefund(RefundRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getRefundNo(), "", "通道未实现退款能力");
	}

	/**
	 * 查询退款结果。
	 *
	 * @param req 查询请求
	 * @return 通道统一结果
	 */
	default ChannelResult queryRefund(RefundRequest req) {
		return ChannelResult.pending(req.getChannelCode(), req.getRefundNo(), "", "通道未实现查询能力");
	}

	// ─── 回调操作 ──────────────────────────────────────────────────────────

	/**
	 * 按业务场景解析三方回调报文。
	 * 默认沿用历史统一解析逻辑；若同一通道在绑卡/支付/退款/代付场景下报文结构或解密方式不同，
	 * 可按场景覆写此方法。
	 *
	 * @param opType  业务操作类型
	 * @param rawBody 原始回调报文
	 * @return 解析后的标准结果
	 */
	default ChannelResult parseCallback(OpType opType, String rawBody, PlatformChannelConfig config) {
		return null;
	}

	/**
	 * 生成三方要求的回调应答报文（各通道格式不同）。
	 *
	 * @param success 是否处理成功
	 * @return 回应报文字段（JSON/XML/纯文本等）
	 */
	default String callbackAck(boolean success) {
		return "fail";
	}

	/**
	 * 生成三方要求的回调应答报文，可基于原始回调报文生成应答头。
	 *
	 * @param success 是否处理成功
	 * @param rawBody 原始回调报文
	 * @return 回应报文字段（JSON/XML/纯文本等）
	 */
	default String callbackAck(boolean success, String rawBody) {
		return callbackAck(success);
	}



	// ─── 账户操作 ──────────────────────────────────────────────────────────

	/**
	 * 商户注册
	 */
	default ChannelResult merchantRegister(MerchantRequest req) {
		return ChannelResult.pending(req.getChannelCode(), "", "", "通道未实现商户注册能力");
	}

	/**
	 * 商户信息查询
	 */
	default ChannelResult merchantInfo(MerchantRequest req) {
		return ChannelResult.pending(req.getChannelCode(), "", "", "通道未实现商户信息查询能力");
	}

	/**
	 * 商户余额查询
	 */
	default ChannelResult merchantBalance(MerchantRequest req){
		return ChannelResult.pending(req.getChannelCode(), "", "", "通道未实现商户余额查询能力");
	}

	/**
	 * 商户充值
	 */
	default ChannelResult merchantRecharge(MerchantRequest req){
		return ChannelResult.pending(req.getChannelCode(), "", "", "通道未实现商户充值能力");
	}

	/**
	 * 商户转账
	 */
	default ChannelResult merchantTransfer(MerchantRequest req){
		return ChannelResult.pending(req.getChannelCode(), "", "", "通道未实现商户转账能力");
	}

	/**
	 * 查询商户转账结果
	 */
	default ChannelResult queryMerchantTransfer(MerchantRequest req){
		return ChannelResult.pending(req.getChannelCode(), req.getTransferRequest().getRequestNo(), "", "通道未实现查询能力");
	}

	/**
	 * 商户提现
	 */
	default ChannelResult merchantWithdraw(MerchantRequest req){
		return ChannelResult.pending(req.getChannelCode(), "", "", "通道未实现商户提现能力");
	}
}
