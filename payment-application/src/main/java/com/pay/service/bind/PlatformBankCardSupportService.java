package com.pay.service.bind;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.pay.adapter.ChannelRegistry;
import com.pay.channel.BindRequest;
import com.pay.channel.ChannelResult;
import com.pay.config.PlatformChannelConfig;
import com.pay.domain.entity.PlatformChannelSupportedBankDO;
import com.pay.domain.enums.type.OpLogType;
import com.pay.exception.PaymentException;
import com.pay.mapper.PlatformChannelSupportedBankMapper;
import com.pay.oplog.PlatformOpLogService;
import com.pay.service.support.PlatformBaseService;
import com.pay.service.bind.command.ResolvedBankSupport;
import com.pay.service.bind.result.VerifyBindCmd;
import com.pay.util.PlatformOrderNoGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.BooleanUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Optional;
import java.util.Objects;

/**
 * 通道银行卡支持性解析服务。
 *
 * <p>职责：
 * <ul>
 *   <li>优先调用通道卡 Bin 能力解析银行信息。</li>
 *   <li>结合本地银行支持表补齐银行编码、联行号等缺失字段。</li>
 *   <li>在绑卡发起前统一给出“支持/不支持”的校验结论。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformBankCardSupportService extends PlatformBaseService {

	/** 通道扩展配置中声明支持卡 Bin 查询的开关键。 */
	private static final String SUPPORT_CARD_BIN_QUERY_KEY = "supportCardBinQuery";
	/** 解析结果来源：通道卡 Bin 接口。 */
	private static final String SOURCE_CARD_BIN = "CARD_BIN";
	/** 解析结果来源：本地人工配置。 */
	private static final String SOURCE_MANUAL = "MANUAL";

	private final ChannelRegistry                       channelRegistry;
	private final PlatformOrderNoGenerator              orderNoGen;
	private final PlatformOpLogService                  platformOpLogService;
	private final PlatformChannelSupportedBankMapper    platformChannelSupportedBankMapper;

	/**
	 * 解析绑卡校验请求的银行支持信息。
	 *
	 * @param cmd 绑卡验证命令
	 * @return 银行支持性解析结果
	 */
	public ResolvedBankSupport resolve(VerifyBindCmd cmd) {
		String verifyBindNo = orderNoGen.generateVerifyBindEventId();
		long logId = saveLog(verifyBindNo, OpLogType.BIND_VERIFY, cmd.getChannelCode(), cmd);

		ChannelRegistry.AdapterWithConfig ac = channelRegistry.get(cmd.getChannelCode());
		try {
			ResolvedBankSupport result;
			if (supportsCardBinQuery(ac.getConfig())) {
				result = resolveByCardBin(cmd, verifyBindNo, logId, ac);
			} else {
				result = resolveByManualConfig(cmd.getChannelCode(), cmd.getBankName(), cmd.getBankBranchName(), cmd.getBankShortName());
			}
			platformOpLogService.logBizResult(logId, result, ChannelResult.Status.SUCCESS, null, null);
			return result;
		} catch (RuntimeException ex) {
			platformOpLogService.logBizResult(logId, cmd, ChannelResult.Status.FAILED, "VERIFY_FAILED", ex.getMessage());
			throw ex;
		}
	}

	/**
	 * 使用卡 Bin 能力优先解析银行信息。
	 *
	 * @param cmd 绑卡验证命令
	 * @param verifyBindNo 本次校验事件号
	 * @param logId 操作日志主键
	 * @param adapterWithConfig 通道适配器和配置
	 * @return 银行支持性解析结果
	 */
	private ResolvedBankSupport resolveByCardBin(VerifyBindCmd cmd,String verifyBindNo, Long logId, ChannelRegistry.AdapterWithConfig adapterWithConfig) {
		BindRequest req = BindRequest.builder()
				.channelCode(cmd.getChannelCode())
				.bankCardNo(cmd.getBankCardNo())
				.bindOrderNo(verifyBindNo)
				.logId(logId)
				.config(adapterWithConfig.getConfig())
				.build();
		ChannelResult result = adapterWithConfig.getAdapter().queryCardBin(req);
		if (ObjectUtils.isEmpty(result)) {
			throw new PaymentException("BANK_CARD_VERIFY_FAILED", "卡Bin查询返回为空: " + cmd.getChannelCode());
		}
		if (!Objects.equals(result.getStatus(), ChannelResult.Status.SUCCESS)) {
			throw new PaymentException("BANK_CARD_UNSUPPORTED",
					StringUtils.firstNonBlank(result.getFailMsg(), "当前通道不支持该银行卡"));
		}

		// 优先从扩展字段取，扩展字段为空时尝试从原始响应解析
		String bankName = StringUtils.firstNonBlank(extValue(result, "bankName"), extractBankName(result, cmd.getBankName()));
		String bankBranchName = StringUtils.firstNonBlank(extValue(result, "bankBranchName"), cmd.getBankBranchName());
		String bankCode = StringUtils.firstNonBlank(extValue(result, "bankCode"), extractBankCode(result));
		String bankShortName = StringUtils.firstNonBlank(extValue(result, "bankShortName"), extractBankShortName(result), cmd.getBankShortName());
		String bankCardCode = StringUtils.firstNonBlank(extValue(result, "bankCardCode"), extractBankCardCode(result));
		String bankCardCnaps = StringUtils.firstNonBlank(extValue(result, "bankCardCnaps"), extractBankCardCnaps(result));

		// 命中不支持名单时直接拒绝，优先于数据库补全逻辑
		rejectIfUnsupported(cmd.getChannelCode(), bankName, bankShortName);

		// 如果接口查询不到，从数据库中匹配
		Optional<PlatformChannelSupportedBankDO> mapping = findSupportedMapping(cmd.getChannelCode(), bankName, bankShortName);
		if (mapping.isPresent()) {
			PlatformChannelSupportedBankDO item = mapping.get();
			// bankCode 优先以接口返回为准，接口未返回时用数据库配置补全
			if (StringUtils.isBlank(bankCode)) {
				bankCode = item.getBankCode();
			}
			// 其余字段均以接口返回优先，数据库配置作为兜底
			bankCardCode = StringUtils.firstNonBlank(bankCardCode, item.getBankCardCode());
			bankCardCnaps = StringUtils.firstNonBlank(bankCardCnaps, item.getBankCardCnaps());
			bankShortName = StringUtils.firstNonBlank(bankShortName, item.getBankShortName());
			bankName = StringUtils.firstNonBlank(bankName, item.getBankName());
			bankBranchName = StringUtils.firstNonBlank(bankBranchName, item.getBankBranchName());
		}

		// bankCode 为空时无法发起代扣，需人工补充通道银行配置
		if (StringUtils.isBlank(bankCode)) {
			throw new PaymentException("BANK_CARD_VERIFY_FAILED",
					"卡Bin查询成功，但未解析到银行编码，请补充通道银行配置: " + cmd.getChannelCode());
		}
		return ResolvedBankSupport.builder()
				.rawResponse(result.getRawResponse())
				.supported(true)
				.bankCode(bankCode)
				.bankName(bankName)
				.bankBranchName(bankBranchName)
				.bankCardCode(bankCardCode)
				.bankCardCnaps(bankCardCnaps)
				.bankShortName(bankShortName)
				.source(SOURCE_CARD_BIN)
				.build();
	}

	/**
	 * 通道未提供卡 Bin 能力时，按入参和本地配置回退解析。
	 *
	 * @param channelCode 通道编码
	 * @param inputBankName 银行名称
	 * @param inputBankBranchName 支行名称
	 * @param bankShortName 银行简称
	 * @return 银行支持性解析结果
	 */
	private ResolvedBankSupport resolveByManualConfig(String channelCode,
	                                                  String inputBankName,
	                                                  String inputBankBranchName,
	                                                  String bankShortName) {
		rejectIfUnsupported(channelCode, inputBankName, bankShortName);
		Optional<PlatformChannelSupportedBankDO> supportedMapping = findSupportedMapping(channelCode, inputBankName, bankShortName);
		if (ObjectUtils.isEmpty(supportedMapping) || !supportedMapping.isPresent()) {
			return ResolvedBankSupport.builder()
					.supported(true)
					.bankCode(null)
					.bankName(inputBankName)
					.bankBranchName(inputBankBranchName)
					.bankCardCode(null)
					.bankCardCnaps(null)
					.bankShortName(bankShortName)
					.source("DEFAULT")
					.build();
		}

		PlatformChannelSupportedBankDO item = supportedMapping.get();
		return ResolvedBankSupport.builder()
				.supported(true)
				.bankCode(item.getBankCode())
				.bankName(item.getBankName())
				.bankBranchName(item.getBankBranchName())
				.bankCardCode(item.getBankCardCode())
				.bankCardCnaps(item.getBankCardCnaps())
				.bankShortName(item.getBankShortName())
				.source(SOURCE_MANUAL)
				.build();
	}

	/**
	 * 查询当前通道下银行名称或简称的支持映射。
	 *
	 * @param channelCode 通道编码
	 * @param bankName 银行名称
	 * @param bankShortName 银行简称
	 * @return 命中的通道银行配置
	 */
	private Optional<PlatformChannelSupportedBankDO> findSupportedMapping(String channelCode,
	                                                                      String bankName,
	                                                                      String bankShortName) {
		String normalizedBankName = StringUtils.trimToNull(bankName);
		String normalizedShortName = StringUtils.upperCase(bankShortName);
		if (normalizedBankName == null && normalizedShortName == null) {
			return Optional.empty();
		}
		return platformChannelSupportedBankMapper.selectSupportedMatch(
				channelCode,
				normalizedBankName,
				normalizedShortName);
	}

	/**
	 * 命中不支持名单时直接拒绝当前绑卡校验。
	 *
	 * @param channelCode 通道编码
	 * @param bankName 银行名称
	 * @param bankShortName 银行简称
	 */
	private void rejectIfUnsupported(String channelCode, String bankName, String bankShortName) {
		String normalizedBankName = StringUtils.trimToNull(bankName);
		String normalizedShortName = StringUtils.upperCase(bankShortName);
		if (normalizedBankName == null && normalizedShortName == null) {
			return;
		}
		Optional<PlatformChannelSupportedBankDO> supportedBankList = platformChannelSupportedBankMapper.selectUnsupportedMatch(channelCode, normalizedBankName, normalizedShortName);
		if (ObjectUtils.isNotEmpty(supportedBankList) && supportedBankList.isPresent()) {
			PlatformChannelSupportedBankDO supportedBank = supportedBankList.get();
			throw new PaymentException("BANK_CARD_UNSUPPORTED",
					"当前通道已配置为不支持该银行: " + StringUtils.firstNonBlank(supportedBank.getBankName(), supportedBank.getBankShortName(), channelCode));

		}
	}

	/**
	 * 判断通道是否声明支持卡 Bin 查询能力。
	 *
	 * @param config 通道运行配置
	 * @return {@code true} 表示应优先调用卡 Bin 接口
	 */
	private boolean supportsCardBinQuery(PlatformChannelConfig config) {
		if (ObjectUtils.isEmpty(config)) {
			return false;
		}
		String value = StringUtils.trimToNull(config.getExtra(SUPPORT_CARD_BIN_QUERY_KEY));
		return BooleanUtils.toBoolean(value) || Objects.equals("1", value);
	}

	/**
	 * 从通道扩展字段或原始响应中提取银行名称。
	 */
	private String extractBankName(ChannelResult result, String fallback) {
		String fromExt = StringUtils.firstNonBlank(extValue(result, "bankName"), extValue(result, "bank_name"));
		if (StringUtils.isNotBlank(fromExt)) {
			return fromExt;
		}
		Object raw = result.getRawResponse();
		if (raw instanceof Map) {
			Map<?, ?> map = (Map<?, ?>) raw;
			return StringUtils.firstNonBlank(Objects.toString(map.get("bankName")), Objects.toString(map.get("bank_name")), fallback);
		}
		if (raw instanceof JSONObject) {
			JSONObject json = (JSONObject) raw;
			return StringUtils.firstNonBlank(json.getString("bankName"), json.getString("bank_name"), fallback);
		}
		return fallback;
	}

	/**
	 * 从通道扩展字段或原始响应中提取银行编码。
	 */
	private String extractBankCode(ChannelResult result) {
		String fromExt = StringUtils.firstNonBlank(extValue(result, "bankCode"), extValue(result, "bank_code"), extValue(result, "bankType"));
		if (StringUtils.isNotBlank(fromExt)) {
			return fromExt;
		}
		Object raw = result.getRawResponse();
		if (raw instanceof Map) {
			Map<?, ?> map = (Map<?, ?>) raw;
			return StringUtils.firstNonBlank(Objects.toString(map.get("bankCode")), Objects.toString(map.get("bank_code")), Objects.toString(map.get("bank_type")));
		}
		if (raw instanceof JSONObject) {
			JSONObject json = (JSONObject) raw;
			return StringUtils.firstNonBlank(json.getString("bankCode"), json.getString("bank_code"), json.getString("bank_type"));
		}
		if (raw instanceof String && StringUtils.isNotBlank((String) raw)) {
			try {
				JSONObject json = JSON.parseObject((String) raw);
				return StringUtils.firstNonBlank(json.getString("bankCode"), json.getString("bank_code"), json.getString("bank_type"));
			} catch (Exception ex) {
				log.debug("[platform] [BankCardSupport] 原始卡Bin响应无法解析为JSON: {}", ex.getMessage());
			}
		}
		return null;
	}

	/**
	 * 提取并标准化银行简称。
	 */
	private String extractBankShortName(ChannelResult result) {
		return StringUtils.upperCase(StringUtils.firstNonBlank(extValue(result, "bankShortName"), extValue(result, "bank_short_name")));
	}

	/**
	 * 提取银行卡卡类别编码。
	 *
	 * @param result 通道返回结果
	 * @return 卡类别编码
	 */
	private String extractBankCardCode(ChannelResult result) {
		String fromExt = StringUtils.firstNonBlank(extValue(result, "bankCardCode"), extValue(result, "bank_card_code"));
		if (StringUtils.isNotBlank(fromExt)) {
			return fromExt;
		}
		return null;
	}

	/**
	 * 提取银行卡联行号。
	 *
	 * @param result 通道返回结果
	 * @return 联行号
	 */
	private String extractBankCardCnaps(ChannelResult result) {
		String fromExt = StringUtils.firstNonBlank(extValue(result, "bankCardCnaps"), extValue(result, "bank_card_cnaps"),
				extValue(result, "bankCnaps"), extValue(result, "bank_cnaps"));
		if (StringUtils.isNotBlank(fromExt)) {
			return fromExt;
		}
		return null;
	}

	/**
	 * 优先从扩展字段读取指定键。
	 *
	 * @param result 通道返回结果
	 * @param key 扩展字段键
	 * @return 对应字符串值
	 */
	private String extValue(ChannelResult result, String key) {
		Map<String, String> ext = result.getExtResponse();
		return ObjectUtils.isEmpty(ext) ? null : ext.get(key);
	}

}
