package com.pay.service.bind.result;

import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformBindCardDO;

@lombok.Data
@lombok.Builder
/**
 * 解绑卡服务结果。
 */
public class UnbindResult {
	/**
	 * 用户卡记录 ID
	 */
	private Long userCardId;
	/**
	 * 用户 ID
	 */
	private Long userId;
	/**
	 * 关联绑卡订单号
	 */
	private String bindOrderNo;
	/**
	 * 通道编码
	 */
	private String channelCode;
	/**
	 * 脱敏银行卡号
	 */
	private String bankCardNoMask;
	/**
	 * 解绑状态
	 */
	private ChannelResult.Status status;
	/**
	 * 前端下一步应执行的操作。
	 * 前端应直接依赖此字段驱动 UI，无需自行从 status 推断。
	 */
	private ChannelResult.Action action;
	/**
	 * 通道流水号
	 */
	private String channelTraceNo;
	/**
	 * 展示给调用方的结果说明
	 */
	private String message;

	public static UnbindResult from(PlatformBindCardDO card, ChannelResult result) {
		String msg;
		switch (result.getStatus()) {
			case SUCCESS:
				msg = "解绑成功";
				break;
			case FAILED:
				msg = result.getFailMsg() != null ? result.getFailMsg() : "解绑失败";
				break;
			default:
				msg = "解绑处理中，请稍候";
				break;
		}
		return UnbindResult.builder()
				.userCardId(card == null ? null : card.getId())
				.userId(card == null ? null : card.getUserId())
				.bindOrderNo(card == null ? null : card.getBindOrderNo())
				.channelCode(card == null ? null : card.getChannelCode())
				.bankCardNoMask(card == null ? null : card.getBankCardNoMask())
				.status(result.getStatus())
				.action(result.getAction())
				.channelTraceNo(result.getChannelTraceNo())
				.message(msg)
				.build();
	}
}