package com.pay.oplog;

import com.alibaba.fastjson2.JSONObject;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import com.pay.mapper.PlatformOpLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Objects;

/**
 * 支付操作日志服务。
 *
 * 职责划分：
 * - 第一阶段：记录业务入参（尚未发起三方请求）；
 * - 第二阶段：记录发往三方的请求报文；
 * - 第三阶段：记录三方响应、耗时与最终状态；
 * - 可选：记录转换后的业务结果，用于排障与审计。
 */
@Service
@RequiredArgsConstructor
public class PlatformOpLogService {

	private final PlatformOpLogMapper opLogMapper;

	/**
	 * 记录业务方入参（第一阶段，三方调用前）。
	 *
	 * @param bizNo       业务单号
	 * @param opType      操作类型
	 * @param sourceMode  来源（API、回调、后台等）
	 * @param channelCode 通道编码
	 * @param bizRequest  业务入参对象（将序列化存档）
	 * @return 日志ID（用于后续阶段更新）
	 */
	public long logBizRequest(String bizNo, OpLogType opType, OpLogSourceMode sourceMode,
	                          String channelCode, Object bizRequest) {
		return logBizRequest(bizNo, opType, sourceMode, channelCode, bizRequest, null);
	}

	/**
	 * 记录业务方入参（第一阶段，三方调用前），并保留后台人工操作人。
	 *
	 * @param operator 后台操作人（若有）
	 */
	public long logBizRequest(String bizNo, OpLogType opType, OpLogSourceMode sourceMode,
	                          String channelCode, Object bizRequest, String operator) {
		PlatformOpLogDO log = new PlatformOpLogDO();
		log.setBizNo(bizNo);
		log.setOpType(opType);
		log.setChannelCode(channelCode);
		log.setReqSource(sourceMode);
		log.setBizRequest(toString(bizRequest));
		log.setOperator(operator);
		log.setResultStatus(ChannelResult.Status.PROCESSING);
		opLogMapper.insert(log);
		return log.getId();   // 返回 ID，后续更新用
	}

	/**
	 * 追加发往三方的请求参数（第二阶段），支持同一 logId 多次追加。
	 * <p>
	 * 首次调用时直接设置 channel_request；后续调用时自动合并为 JSON 数组，
	 * 例如：[{step1}, {step2}]。适用于需要多次三方调用的业务流程
	 *（如客户放款准备+确认、代扣入金准备+确认）。
	 * </p>
	 *
	 * @param logId           日志ID
	 * @param channelRequest  三方请求对象/报文
	 */
	public void appendChannelRequest(Long logId, Object channelRequest) {
		if (Objects.isNull(logId)) {
			return;
		}
		PlatformOpLogDO existing = opLogMapper.selectById(logId);
		if (existing == null) {
			return;
		}
		String oldValue = existing.getChannelRequest();
		String newValue = toString(channelRequest);
		String merged;
		if (oldValue == null || oldValue.isEmpty() || "{}".equals(oldValue)) {
			merged = newValue;
		} else if (oldValue.startsWith("[")) {
			// 已是 JSON 数组，追加： [obj1, obj2, newObj]
			merged = oldValue.substring(0, oldValue.length() - 1) + "," + newValue + "]";
		} else {
			// 单个 JSON 对象，转换为数组： [oldObj, newObj]
			merged = "[" + oldValue + "," + newValue + "]";
		}
		opLogMapper.updateChannelRequest(logId, merged);
	}

	/**
	 * 记录发往三方的参数（第二阶段）。
	 *
	 * @param logId           第一阶段返回的日志ID
	 * @param channelRequest  三方请求对象/报文
	 */
	public void logChannelRequest(Long logId, Object channelRequest) {
		if (Objects.isNull(logId)) {
			return;
		}
		opLogMapper.updateChannelRequest(logId, toString(channelRequest));
	}

	/**
	 * 记录三方响应（第三阶段，含耗时）。
	 *
	 * @param logId      日志ID
	 * @param result     通道返回结果
	 * @param durationMs 调用耗时（毫秒）
	 */
	public void logChannelResponse(Long logId, ChannelResult result, long durationMs) {
		if (Objects.isNull(logId)) {
			return;
		}
		opLogMapper.updateChannelResponse(
				logId,
				toString(result.getRawResponse()),
				result.getStatus().name(),
				result.getFailCode(),
				result.getFailMsg(),
				(int) durationMs);
	}

	/**
	 * 记录业务侧最终结果（可选）。
	 *
	 * @param logId   日志ID
	 * @param result  业务最终结果对象
	 * @param status  最终状态（可空）
	 * @param failCode 失败码（如有）
	 * @param failMsg  失败信息（如有）
	 */
	public void logBizResult(Long logId, Object result, ChannelResult.Status status, String failCode, String failMsg) {
		if (Objects.isNull(logId)) {
			return;
		}
		opLogMapper.updateBizResult(
				logId,
				toString(result),
				status == null ? null : status.name(),
				failCode,
				failMsg);
	}

	/**
	 * 安全序列化：优先 JSON 序列化，异常或空对象时返回空串，避免污染日志字段。
	 */
	String toString(Object obj) {
		if (Objects.isNull(obj)) {
			return "";
		}
		try {
			return JSONObject.toJSONString(obj);
		} catch (Exception e) {
			return "";
		}
	}
}
