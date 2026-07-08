package com.pay.service.inbox;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.entity.PlatformResultInboxDO;
import com.pay.domain.enums.status.ResultInboxConsumeStatus;
import com.pay.domain.enums.type.OpType;
import com.pay.domain.enums.type.ResultInboxSourceType;
import com.pay.mapper.PlatformResultInboxMapper;
import com.pay.util.PlatformOrderNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 结果入箱服务。
 *
 * <p>职责：
 * <ul>
 *   <li>统一接收回调和补偿查询产生的通道结果。</li>
 *   <li>基于来源键和内容摘要完成去重。</li>
 *   <li>提供领取、续租、完成、重试和死信管理能力。</li>
 *   <li>负责通用反序列化，供消费器恢复标准 {@link ChannelResult}。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformResultInboxService {

	private final PlatformResultInboxMapper     platformResultInboxMapper;
	private final PlatformOrderNoGenerator      orderNoGen;

	@Value("${payment.result-inbox.max-retry:20}")
	private int maxRetry;

	/**
	 * 回调结果入箱，并按报文内容去重。
	 *
	 * @return 新事件号；命中去重时返回 {@code null}
	 */
	@Transactional
	public String enqueueCallbackResult(String channelCode,
	                                    OpType opType,
	                                    String rawBody,
	                                    ChannelResult result,
	                                    String bizNo,
	                                    String sourceRef) {
		String opTypeName = opType != null ? opType.name() : null;
		String rawHash = sha256(channelCode + "|" + opTypeName + "|" + rawBody);
		String sourceKey = "CALLBACK:" + channelCode + ":" + nullSafe(opTypeName) + ":" + rawHash;
		return insertInbox(ResultInboxSourceType.CALLBACK, sourceKey, sourceRef, opType, channelCode, bizNo, result);
	}

	/**
	 * 补偿查询结果入箱，并按任务和重试次数去重。
	 *
	 * @param task 补偿任务
	 * @param result 通道标准结果
	 * @return 新事件号；命中去重时返回 {@code null}
	 */
	@Transactional
	public String enqueueCompensationResult(PlatformCompensationTaskDO task, ChannelResult result) {
		String sourceKey = "COMPENSATION:" + task.getTaskId() + ":" + task.getRetryCount();
		return insertInbox(ResultInboxSourceType.COMPENSATION_QUERY, sourceKey, task.getTaskId(),
				task.getOpType(), task.getChannelCode(), task.getBizNo(), result);
	}

	/**
	 * 常规路径领取单个事件，并附带租约。
	 *
	 * @param eventId 事件号
	 * @param consumerId 消费者标识
	 * @param leaseSeconds 租约秒数
	 * @return 已领取的事件；领取失败时返回 {@code null}
	 */
	@Transactional
	public PlatformResultInboxDO claimOne(String eventId, String consumerId, int leaseSeconds) {
		if (eventId == null || consumerId == null) {
			return null;
		}
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime claimUntil = now.plusSeconds(leaseSeconds);
		int updated = platformResultInboxMapper.claim(eventId, consumerId, claimUntil, now);
		if (updated <= 0) {
			return null;
		}
		PlatformResultInboxDO event = platformResultInboxMapper.selectById(eventId);
		if (event == null) {
			return null;
		}
		event.setConsumeStatus(ResultInboxConsumeStatus.PROCESSING);
		event.setClaimedBy(consumerId);
		event.setClaimUntil(claimUntil);
		event.setUpdatedAt(now);
		return event;
	}

	/**
	 * 立即消费路径领取单个事件，忽略 availableAt 限制。
	 *
	 * @param eventId 事件号
	 * @param consumerId 消费者标识
	 * @param leaseSeconds 租约秒数
	 * @return 已领取的事件；领取失败时返回 {@code null}
	 */
	@Transactional
	public PlatformResultInboxDO claimOneImmediate(String eventId, String consumerId, int leaseSeconds) {
		if (eventId == null || consumerId == null) {
			return null;
		}
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime claimUntil = now.plusSeconds(leaseSeconds);
		int updated = platformResultInboxMapper.claimImmediate(eventId, consumerId, claimUntil);
		if (updated <= 0) {
			return null;
		}
		PlatformResultInboxDO event = platformResultInboxMapper.selectById(eventId);
		if (event == null) {
			return null;
		}
		event.setConsumeStatus(ResultInboxConsumeStatus.PROCESSING);
		event.setClaimedBy(consumerId);
		event.setClaimUntil(claimUntil);
		event.setUpdatedAt(now);
		return event;
	}

	/**
	 * 批量领取可消费事件，并为当前消费者加租约。
	 *
	 * @param consumerId 消费者标识
	 * @param limit 最大领取数量
	 * @param leaseSeconds 租约秒数
	 * @return 成功领取的事件列表
	 */
	public List<PlatformResultInboxDO> claimBatch(String consumerId, int limit, int leaseSeconds) {
		LocalDateTime now = LocalDateTime.now();
		LocalDateTime claimUntil = now.plusSeconds(leaseSeconds);
		// 查询当前可消费的候选事件（availableAt <= now，且未被其他消费者持有）
		List<PlatformResultInboxDO> candidates = platformResultInboxMapper.selectAvailable(now, limit);
		List<PlatformResultInboxDO> claimed = new ArrayList<>(candidates.size());
		for (PlatformResultInboxDO candidate : candidates) {
			// 用乐观锁方式抢占：多实例并发时只有一个实例会成功 claim
			int updated = platformResultInboxMapper.claim(candidate.getEventId(), consumerId, claimUntil, now);
			if (updated > 0) {
				// 更新内存对象状态，避免后续再次查库
				candidate.setConsumeStatus(ResultInboxConsumeStatus.PROCESSING);
				candidate.setClaimedBy(consumerId);
				candidate.setClaimUntil(claimUntil);
				candidate.setUpdatedAt(now);
				claimed.add(candidate);
			}
			// updated == 0 表示被其他实例抢占，跳过不加入结果集
		}
		return claimed;
	}

	/**
	 * 将入箱事件反序列化为标准通道结果。
	 *
	 * @param event 入箱事件
	 * @return 通道标准结果
	 */
	public ChannelResult deserialize(PlatformResultInboxDO event) {
		JSONObject json = JSON.parseObject(event.getPayloadJson());
		return ChannelResult.builder()
				.status(ChannelResult.Status.valueOf(json.getString("status")))
				.action(parseAction(json))
				.channelTraceNo(json.getString("channelTraceNo"))
				.channelCode(json.getString("channelCode"))
				.authCode(json.getString("authCode"))
				.redirectUrl(json.getString("redirectUrl"))
				.jsApiParams(json.getString("jsApiParams"))
				.failCode(json.getString("failCode"))
				.failMsg(json.getString("failMsg"))
				.rawResponse(json.get("rawResponse"))
				.build();
	}

	/**
	 * 按事件号查询当前入箱记录。
	 *
	 * @param eventId 事件号
	 * @return 入箱记录
	 */
	public PlatformResultInboxDO getById(String eventId) {
		if (eventId == null) {
			return null;
		}
		return platformResultInboxMapper.selectById(eventId);
	}

	/**
	 * 标记事件处理完成。
	 *
	 * @param eventId 事件号
	 */
	@Transactional
	public void markDone(String eventId) {
		platformResultInboxMapper.markDone(eventId);
	}

	/**
	 * 标记事件需要重试，超过上限后进入死信。
	 *
	 * @param eventId 事件号
	 * @param currentRetry 当前重试次数
	 * @param maxRetry 最大重试次数
	 * @param error 最近一次错误信息
	 */
	@Transactional
	public void markRetry(String eventId, int currentRetry, int maxRetry, String error) {
		// 截断错误信息防止超出表字段长度
		String message = truncate(error, 500);
		// 超出最大重试次数：进入死信，人工介入处理
		if (currentRetry + 1 >= maxRetry) {
			platformResultInboxMapper.markDead(eventId, message);
			return;
		}
		// 指数退避：计算下次可消费时间
		LocalDateTime nextTime = LocalDateTime.now().plusSeconds(computeRetryDelaySeconds(currentRetry + 1));
		platformResultInboxMapper.markRetry(eventId, nextTime, message);
	}

	/**
	 * 通用入箱实现。
	 *
	 * @return 新事件号；命中去重或并发重复时返回 {@code null}
	 */
	private String insertInbox(ResultInboxSourceType sourceType,
	                           String sourceKey,
	                           String sourceRef,
	                           OpType opType,
	                           String channelCode,
	                           String bizNo,
	                           ChannelResult result) {
		String dedupeKey = sourceKey;
		// 前置去重检查：相同 dedupeKey 已存在时直接跳过，避免写库
		if (platformResultInboxMapper.existsByDedupeKey(dedupeKey)) {
			log.info("[platform] [ResultInbox] 跳过重复事件: dedupeKey={}", dedupeKey);
			return null;
		}

		PlatformResultInboxDO inbox = new PlatformResultInboxDO();
		inbox.setEventId(orderNoGen.generateResultEventId());
		inbox.setSourceType(sourceType);
		inbox.setSourceKey(sourceKey);
		// sourceRef 用于关联原始来源（如补偿任务 ID、回调日志 ID）
		inbox.setSourceRef(sourceRef);
		inbox.setOpType(opType);
		inbox.setChannelCode(channelCode);
		inbox.setChannelTraceNo(result != null ? result.getChannelTraceNo() : null);
		inbox.setBizNo(bizNo);
		inbox.setResultStatus(result != null ? result.getStatus() : null);
		// 将整个 ChannelResult 序列化为 JSON，供消费器反序列化时恢复完整结果
		inbox.setPayloadJson(JSON.toJSONString(result));
		inbox.setDedupeKey(dedupeKey);
		inbox.setConsumeStatus(ResultInboxConsumeStatus.NEW);
		// 立即可消费（回调场景无需延迟）
		inbox.setAvailableAt(LocalDateTime.now());
		inbox.setRetryCount(0);
		inbox.setMaxRetry(maxRetry);
		try {
			platformResultInboxMapper.insert(inbox);
			log.info("[platform] [ResultInbox] 事件入箱: eventId={}, sourceType={}, opType={}, bizNo={}, esultStatus={}",
					inbox.getEventId(), sourceType, opType, bizNo,inbox.getResultStatus());
			return inbox.getEventId();
		} catch (DuplicateKeyException e) {
			// 并发写入时 dedupeKey 唯一索引冲突，属于正常幂等场景
			log.info("[platform] [ResultInbox] 并发重复事件，跳过: dedupeKey={}", dedupeKey);
			return null;
		}
	}

	/**
	 * 计算结果入箱的退避重试间隔。
	 *
	 * @param retryCount 下一次重试计数
	 * @return 延迟秒数
	 */
	private int computeRetryDelaySeconds(int retryCount) {
		int[] delays = {5, 15, 30, 60, 120, 300};
		return delays[Math.min(retryCount - 1, delays.length - 1)];
	}

	/**
	 * 计算 SHA-256 摘要，用于构造回调去重键。
	 *
	 * @param value 原始字符串
	 * @return 32 字节摘要的十六进制字符串
	 */
	private String sha256(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
			// 将字节数组转为 64 字符的小写十六进制字符串
			StringBuilder sb = new StringBuilder(bytes.length * 2);
			for (byte b : bytes) {
				sb.append(String.format("%02x", b));
			}
			return sb.toString();
		} catch (Exception e) {
			throw new IllegalStateException("Failed to hash callback payload", e);
		}
	}

	/**
	 * 截断过长错误信息，避免超过表字段长度。
	 */
	private String truncate(String value, int maxLen) {
		if (value == null || value.length() <= maxLen) {
			return value;
		}
		return value.substring(0, maxLen);
	}

	/**
	 * 将空值替换为固定占位字符串。
	 */
	private String nullSafe(String value) {
		return ObjectUtils.defaultIfNull(value, "UNKNOWN");
	}

	/**
	 * 兼容历史字段名解析入箱动作。
	 */
	private ChannelResult.Action parseAction(JSONObject json) {
		String action = StringUtils.trimToNull(json.getString("action"));
		if (action == null) {
			// 兼容历史字段名 "active"（早期版本命名错误）
			action = json.getString("active");
		}
		action = StringUtils.trimToNull(action);
		if (action == null) {
			return ChannelResult.Action.NONE;
		}
		try {
			return ChannelResult.Action.valueOf(action);
		} catch (IllegalArgumentException ex) {
			// 未识别枚举值时降级为 NONE，保证反序列化不抛异常
			log.warn("[platform] [ResultInbox] 未识别的 action，回退为 NONE: {}", action);
			return ChannelResult.Action.NONE;
		}
	}
}
