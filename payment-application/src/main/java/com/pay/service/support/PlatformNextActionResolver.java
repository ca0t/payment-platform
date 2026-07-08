package com.pay.service.support;

import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.BindNextAction;
import com.pay.domain.enums.action.PayNextAction;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.action.RefundNextAction;

import java.util.Objects;

/**
 * 业务层下一步动作解析器。
 *
 * <p>职责：
 * <ul>
 *   <li>将通道层 {@link ChannelResult.Action} 统一映射为业务枚举。</li>
 *   <li>隔离不同业务域对处理中状态的解释差异。</li>
 *   <li>为状态机和查询接口提供一致的 nextAction 语义。</li>
 * </ul>
 */
public final class PlatformNextActionResolver {

	private PlatformNextActionResolver() {
	}

	/**
	 * 将通道层状态与动作映射为支付域 nextAction。
	 */
	public static PayNextAction resolvePayNextAction(ChannelResult.Status status, ChannelResult.Action action) {
		if (!Objects.equals(ChannelResult.Status.PROCESSING, status)) {
			return PayNextAction.NONE;
		}
		ChannelResult.Action resolvedAction = action == null ? ChannelResult.Action.POLL : action;
		switch (resolvedAction) {
			case INPUT_CODE:
				return PayNextAction.INPUT_CODE;
			case REDIRECT:
				return PayNextAction.REDIRECT;
			case OAUTH:
				return PayNextAction.OAUTH;
			case NONE:
			case POLL:
			default:
				return PayNextAction.POLL;
		}
	}

	/**
	 * 根据通道完整结果解析绑卡下一步动作。
	 *
	 * @param result 通道标准结果
	 * @param bindMode 绑卡模式
	 * @return 绑卡域下一步动作
	 */
	public static BindNextAction resolveBindNextAction(ChannelResult result, BindMode bindMode) {
		if (result == null) {
			return BindNextAction.POLL;
		}
		return resolveBindNextAction(result.getStatus(), result.getAction(), bindMode);
	}

	/**
	 * 根据状态、动作和绑卡模式解析绑卡下一步动作。
	 *
	 * @param status 通道状态
	 * @param action 通道动作
	 * @param bindMode 绑卡模式
	 * @return 绑卡域下一步动作
	 */
	public static BindNextAction resolveBindNextAction(ChannelResult.Status status,
	                                                   ChannelResult.Action action,
	                                                   BindMode bindMode) {
		if (Objects.equals(ChannelResult.Status.SUCCESS, status)) {
			return BindNextAction.DONE;
		}
		if (Objects.equals(ChannelResult.Status.FAILED, status)) {
			if (Objects.equals(ChannelResult.Action.SKIPPED, action)) {
				return BindNextAction.SKIPPED;
			}
			return BindNextAction.INITIATE_RETRY;
		}
		if (!Objects.equals(ChannelResult.Status.PROCESSING, status)) {
			return BindNextAction.POLL;
		}
		ChannelResult.Action resolvedAction = action == null ? ChannelResult.Action.POLL : action;
		switch (resolvedAction) {
			case INPUT_CODE:
				return BindNextAction.INPUT_CODE;
			case REDIRECT:
				return BindNextAction.REDIRECT;
			case OAUTH:
				return BindNextAction.OAUTH;
			case ADVANCE:
				return BindNextAction.INITIATE_NEXT;
			case SKIPPED:
				return BindNextAction.SKIPPED;
			case NONE:
			case POLL:
			default:
				return BindNextAction.POLL;
		}
	}

	/**
	 * 解析退款场景下一步动作。
	 *
	 * @param status 通道状态
	 * @param action 通道动作
	 * @return 退款域下一步动作
	 */
	public static RefundNextAction resolveRefundNextAction(ChannelResult.Status status, ChannelResult.Action action) {
		if (!Objects.equals(ChannelResult.Status.PROCESSING, status)) {
			return RefundNextAction.NONE;
		}
		return RefundNextAction.POLL;
	}

}
