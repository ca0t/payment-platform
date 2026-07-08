package com.pay.channel;

import com.pay.channel.merchant.result.MerchantResult;
import lombok.Builder;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;
import java.util.Map;

/**
 * 统一通道结果模型 —— 所有通道操作的标准出参，屏蔽三方私有状态码。
 */
@Getter
@Builder
@ToString
public class ChannelResult {

	public enum Status {
		/**
		 * 初态：初始化
		 */
		INIT("初始化"),
		/**
		 * 中间态：处理中
		 */
		PROCESSING("处理中"),
		/**
		 * 终态：明确成功
		 */
		SUCCESS("成功"),
		/**
		 * 终态：明确失败
		 */
		FAILED("失败");

		// 描述字段
		private final String desc;

		// 构造函数
		Status(String desc) {
			this.desc = desc;
		}

		// Getter
		public String getDesc() {
			return desc;
		}
	}

	public enum Action {
		/**
		 * 无需动作
		 */
		NONE("无"),
		/**
		 * 等待异步回调，前端可按策略轮询
		 */
		POLL("等待异步通知"),
		/**
		 * 弹出短信验证码输入框
		 */
		INPUT_CODE("输入短信验证码"),
		/**
		 * 跳转三方页面
		 */
		REDIRECT("跳转三方页面"),
		/**
		 * 支付宝或微信的授权页面
		 */
		OAUTH("授权"),
		/**
		 * 跳过
		 */
		SKIPPED("跳过"),
		/**
		 * 通知前端自行处理
		 */
		ADVANCE("自行处理");

		// 描述字段
		private final String desc;

		// 构造函数
		Action(String desc) {
			this.desc = desc;
		}

		// Getter
		public String getDesc() {
			return desc;
		}
	}

	/**
	 * 终态：成功/失败/待处理
	 */
	private final Status status;
	/**
	 * 动作
	 */
	private final Action action;
	/**
	 * 中台流水号
	 */
	private final String traceNo;
	/**
	 * 三方渠道流水号
	 */
	private final String channelTraceNo;
	/**
	 * 支付通道码
	 */
	private final String channelCode;
	/**
	 * 绑卡协议号 / openid / uid
	 */
	private final String authCode;
	/**
	 * H5 收银台跳转地址
	 */
	private final String redirectUrl;
	/**
	 * 微信 JSAPI 参数 JSON
	 */
	private final String jsApiParams;
	/**
	 * 标准化失败码
	 */
	private final String failCode;
	/**
	 * 标准化失败消息
	 */
	private final String failMsg;
	/**
	 * 三方渠道时间
	 */
	private final Instant channelTime;
	/**
	 * 商户信息
	 */
	private final MerchantResult merchantResult;
	/**
	 * 原始报文存档
	 */
	private final Object rawResponse;
	/**
	 * 拓展参数
	 */
	private final Map<String, String> extResponse;

	/**
	 * 判断通道操作是否成功。
	 *
	 * @return 当状态为 {@link Status#SUCCESS} 时返回 true，否则返回 false
	 */
	public boolean isSuccess() {
		return Status.SUCCESS == status;
	}

	/**
	 * 判断通道操作是否终态。
	 *
	 * @return 当状态为 {@link Status#SUCCESS} 或 {@link Status#FAILED} 时返回 true，否则返回 false
	 */
	public boolean isFinalState() {
		return Status.SUCCESS == status || Status.FAILED == status;
	}

	// ─── Convenience factory methods ───────────────────────────────────────

	/**
	 * 表示操作成功，不需要任何操作
	 */
	public static ChannelResult success(String channelCode, String traceNo, String channelTraceNo, Object rawResponse) {
		return ChannelResult.builder()
				.status(Status.SUCCESS)
				.action(Action.NONE)
				.channelTime(Instant.now())
				.channelCode(channelCode)
				.traceNo(traceNo)
				.channelTraceNo(channelTraceNo)
				.rawResponse(rawResponse)
				.build();
	}

	/**
	 * 表示操作成功，不需要任何操作，同时回传一个授权码
	 */
	public static ChannelResult success(String channelCode, String traceNo, String channelTraceNo, String authCode, Object rawResponse) {
		return ChannelResult.builder()
				.status(Status.SUCCESS)
				.action(Action.NONE)
				.channelCode(channelCode)
				.channelTime(Instant.now())
				.traceNo(traceNo)
				.channelTraceNo(channelTraceNo)
				.authCode(authCode)
				.rawResponse(rawResponse)
				.build();
	}

	/**
	 * 表示操作处理中，但由调用方显式指定下一动作。
	 */
	public static ChannelResult processing(String channelCode, String traceNo, String channelTraceNo, Action action, Object rawResponse) {
		return ChannelResult.builder()
				.status(Status.PROCESSING)
				.action(action == null ? Action.NONE : action)
				.channelTime(Instant.now())
				.channelCode(channelCode)
				.traceNo(traceNo)
				.channelTraceNo(channelTraceNo)
				.rawResponse(rawResponse)
				.build();
	}

	/**
	 * 标识操作需要等待，可以主动查询，也可以等待回调通道
	 */
	public static ChannelResult pending(String channelCode, String traceNo, String channelTraceNo, Object rawResponse) {
		return processing(channelCode, traceNo, channelTraceNo,Action.POLL, rawResponse);
	}

	/**
	 * 表示操作需要输入验证码确认
	 */
	public static ChannelResult needConfirm(String channelCode, String traceNo, String channelTraceNo, Object rawResponse) {
		return processing(channelCode, traceNo, channelTraceNo,Action.INPUT_CODE, rawResponse);
	}

	/**
	 * 表示操作需要跳转到三方页面
	 */
	public static ChannelResult redirect(String channelCode, String traceNo, String channelTraceNo, String url, Object rawResponse) {
		return ChannelResult.builder()
				.status(Status.PROCESSING)
				.action(Action.REDIRECT)
				.channelCode(channelCode)
				.traceNo(traceNo)
				.channelTraceNo(channelTraceNo)
				.redirectUrl(url)
				.channelTime(Instant.now())
				.rawResponse(rawResponse)
				.build();
	}

	/**
	 * 表示操作需要跳转授权页面。
	 */
	public static ChannelResult oauth(String channelCode, String traceNo, String channelTraceNo, String url, Object rawResponse) {
		return processing(channelCode, traceNo, channelTraceNo,Action.OAUTH, rawResponse);
	}

	/**
	 * 创建一个表示操作失败的 ChannelResult 带授权码实例。
	 *
	 * @param channelCode 支付通道码，标识具体的支付渠道
	 * @param failCode    失败码
	 * @param failMsg     失败消息
	 * @return 构建好的 ChannelResult 对象，状态为 FAILED
	 */
	public static ChannelResult failed(String channelCode, String traceNo, String channelTraceNo, String failCode, String failMsg, Object rawResponse) {
		return ChannelResult.builder()
				.status(Status.FAILED)
				.action(Action.NONE)
				.channelTime(Instant.now())
				.traceNo(traceNo)
				.channelTraceNo(channelTraceNo)
				.channelCode(channelCode)
				.failCode(failCode)
				.failMsg(failMsg)
				.rawResponse(rawResponse)
				.build();
	}

	/**
	 * 表示当前通道已跳过，调用方可继续推进下一通道。
	 */
	public static ChannelResult skipped(String channelCode, String traceNo, String channelTraceNo, String failCode, String failMsg, Object rawResponse) {
		return ChannelResult.builder()
				.status(Status.FAILED)
				.action(Action.SKIPPED)
				.channelTime(Instant.now())
				.traceNo(traceNo)
				.channelTraceNo(channelTraceNo)
				.channelCode(channelCode)
				.failCode(failCode)
				.failMsg(failMsg)
				.rawResponse(rawResponse)
				.build();
	}
}
