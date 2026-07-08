package com.pay.channel;

import com.pay.config.PlatformChannelConfig;
import com.pay.domain.enums.mode.BindMode;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

/**
 * 绑卡请求。
 * 支持 H5 跳转、短信验证、OAuth 等多种绑卡模式。
 */
@Getter
@Builder
public class BindRequest {
	//系统生成唯一编号
	private final String bindOrderNo;
	//通道代码
	private final String channelCode;
	//绑卡方式 REDIRECT_H5 / SMS_VERIFY / OAUTH_*
	private final BindMode bindMode;
	//银行卡号
	private final String bankCardNo;
	//银行名称
	private final String bankName;
	//支行名称
	private String bankBranchName;
	//银行简称
	private String bankShortName;
	//银行联行号
	private final String bankCnaps;
    //用户ID
    private final Long userId;
	//身份证号码
	private final String idCardNo;
	//用户姓名
	private final String userName;
	//手机号码
	private final String mobile;
	//confirmBind时传入
	private final String smsCode;
	//confirmBind/queryBind时传入
	private final String channelTraceNo;
	//回调地址
	private final String notifyUrl;
	private final String returnUrl;
	//用户ip
	private final String clientIp;
	//协议号
	private final String authCode;
	//绑卡订单快照
	private final BindOrderSnapshot bindOrderSnapshot;
	//绑卡卡片快照
	private final BindCardSnapshot bindCardSnapshot;
	//额外参数
	private final Map<String, String> extra;

	/**
	 * 便捷方法：取扩展参数，不存在时返回 defaultValue。
	 *
	 * @param key 扩展键
	 * @param defaultValue 缺省值
	 * @return 值或缺省值
	 */
	public String getExtra(String key, String defaultValue) {
		if (extra == null) {
			return defaultValue;
		}
		return extra.getOrDefault(key, defaultValue);
	}

	/**
	 * 便捷方法：取扩展参数。
	 *
	 * @param key 扩展键
	 * @return 值，可能为 null
	 */
	public String getExtra(String key) {
		return getExtra(key, null);
	}

	//日志id
	private Long logId;
	// 绑定通道的配置
	@Setter
	private PlatformChannelConfig config;
}
