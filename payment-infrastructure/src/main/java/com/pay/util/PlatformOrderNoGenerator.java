package com.pay.util;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.redisson.api.RScript;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;

/**
 * 平台订单号生成器。
 *
 * 生成规则：配置前缀 + 业务编码(1位) + 年月日(6位) + 当天秒数(5位) + 序列(4位)；
 * 通过 Redis 脚本按秒粒度递增，保证同一秒内的有序与唯一，整体长度不超过 32 位。
 */
@Component
@RequiredArgsConstructor
public class PlatformOrderNoGenerator {

	private static final int MAX_LENGTH = 32;
	private static final long KEY_TTL_SECONDS = 60L;
	private static final String SEQUENCE_SCRIPT =
			"local value = redis.call('INCR', KEYS[1]); " +
			"if value == 1 then redis.call('EXPIRE', KEYS[1], ARGV[1]); end; " +
			"return value;";
	private final RedissonClient redissonClient;

	@Value("${payment.order-no.prefix:}")
	private String orderNoPrefix;

	public String generatePayNo() {
		return generate(0);
	}

	public String generateBindOrderNo() {
		return generate(1);
	}

	public String generatePayoutNo() {
		return generate(2);
	}

	public String generateRefundNo() {
		return generate(3);
	}

	public String generateTaskId() {
		return generate(4);
	}

	public String generateBindGroupNo() {
		return generate(5);
	}

	public String generateResultEventId() {
		return generate(6);
	}

	public String generateVerifyBindEventId() {
		return generate(7);
	}


	/**
	 * 生成带配置前缀的订单号。
	 *
	 * @param prefix 业务编码：0-支付，1-绑卡子单，2-代付，3-退款，4-补偿任务，5-绑卡批次，6-绑卡分组，7-结果事件，8-绑卡验证
	 * @return 配置前缀 + 16 位字符串（整体不超过 32 位，内部已做截断保护）
	 */
	public String generate(Integer prefix) {
		try {
			// 获取当前时间戳（秒级）
			long currentTimestamp = System.currentTimeMillis() / 1000;

			// 计算当天0点的时间戳
			long todayStart = currentTimestamp - (currentTimestamp % 86400);

			// 当天已经过去的秒数
			long secondsSinceStartOfDay = currentTimestamp - todayStart;

			// 格式化日期部分 (yyMMdd)
			String yyMMdd = new SimpleDateFormat("yyMMdd").format(new Date(currentTimestamp * 1000));

			// 秒数部分 (5位，不足补0)
			String secondsPart = StringUtils.leftPad(String.valueOf(secondsSinceStartOfDay), 5, '0');

			// Redis key: 业务类型 + 日期 + 秒数（按秒分组，确保同一秒内的有序性）
			String redisKey = "pay_generate:" + prefix + ":" + yyMMdd + ":" + secondsPart;

			long sequence = nextSequence(redisKey);
			// 序列号部分 (4位，不足补0)
			String sequencePart = StringUtils.leftPad(String.valueOf(sequence), 4, '0');

			// 组装完整订单号：业务编码(1) + 年月日(6) + 秒数(5) + 序号(4) = 16位
			String result = StringUtils.defaultString(orderNoPrefix) + prefix + yyMMdd + secondsPart + sequencePart;

			return ensureMax32(result);
		} catch (Exception e) {
			throw new RuntimeException("Failed to generate unique number", e);
		}
	}

	/**
	 * 获取下一序列号（按秒维度自增并设置短 TTL，避免 key 长期累积）。
	 */
	private long nextSequence(String redisKey) {
		Number sequence = redissonClient.getScript(StringCodec.INSTANCE).eval(
				RScript.Mode.READ_WRITE,
				SEQUENCE_SCRIPT,
				RScript.ReturnType.INTEGER,
				Collections.<Object>singletonList(redisKey),
				KEY_TTL_SECONDS
		);
		return sequence.longValue();
	}

	/**
	 * 确保长度 <= 32，超长自动保留末尾 32 位（保留时序与唯一性）。
	 */
	private String ensureMax32(String id) {
		if (id.length() <= MAX_LENGTH) {
			return id;
		}
		// 截断后 32 位仍然具有唯一性，因为前方部分由日期+秒数+redis 序列构成
		return id.substring(id.length() - MAX_LENGTH);
	}
}
