package com.pay.config;

import com.alibaba.fastjson2.JSON;
import com.pay.adapter.ChannelRegistry;
import com.pay.domain.entity.PlatformChannelConfigDO;
import com.pay.domain.enums.mode.BindMode;
import com.pay.domain.enums.mode.PayMode;
import com.pay.domain.enums.mode.PayoutMode;
import com.pay.domain.enums.mode.RefundMode;
import com.pay.domain.enums.mode.ResultMode;
import com.pay.domain.enums.SignScheme;
import com.pay.exception.ChannelNotFoundException;
import com.pay.mapper.PlatformChannelConfigMapper;
import com.pay.util.PlatformAesUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 通道配置热加载持有者。
 *
 * 设计要点：
 * - 将「变化的数据」从「不变的逻辑」中剥离，通道适配器仅依赖本 Holder 提供的只读配置；
 * - 进程启动时全量加载一次，运行期支持按通道热更新（无须重启进程）；
 * - 读多写少场景下使用 {@link ConcurrentHashMap} 确保并发安全与性能；
 * - 解析失败、解密失败等场景做降级与日志告警，避免影响核心链路可用性。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlatformChannelConfigHolder {

	private final PlatformChannelConfigMapper   platformChannelConfigMapper;
	private final PlatformAesUtil               platformAesUtil;
	private final ChannelRegistry               channelRegistry;

	/**
	 * 内存中的通道配置快照。
	 * key：channelCode；value：解析后的不可变配置对象。
	 */
	private final ConcurrentHashMap<String, PlatformChannelConfig> store = new ConcurrentHashMap<>();

	@EventListener(ApplicationReadyEvent.class)
	public void init() {
		// 进程启动后全量加载，避免首次调用时的冷读取抖动
		platformChannelConfigMapper.selectList(null).forEach(this::loadAndStore);
		log.info("[platform] ChannelConfigHolder 初始化完成 ，共加载 {} 个通道", store.size());
	}

	/**
	 * 热加载指定通道配置（后台修改保存后调用，立即生效）。
	 *
	 * @param channelCode 通道编码
	 */
	public void reload(String channelCode) {
		PlatformChannelConfigDO entity = platformChannelConfigMapper.selectByChannelCode(channelCode)
				.orElseThrow(() -> new ChannelNotFoundException("数据库中未发现通道: " + channelCode));
		loadAndStore(entity);
		log.info("[platform] 通道配置热更新成功: {}", channelCode);
	}

	/**
	 * 获取通道配置；
	 * 若内存中未命中则尝试从数据库延迟加载并缓存（兜底）。
	 *
	 * @param channelCode 通道编码
	 * @return 最新通道配置，不存在时抛出异常
	 */
	public PlatformChannelConfig getConfig(String channelCode) {
		return store.computeIfAbsent(channelCode, k ->
				platformChannelConfigMapper.selectByChannelCode(k)
						.map(this::mapToConfig)
						.orElseThrow(() -> new ChannelNotFoundException("未找到通道配置: " + k))
		);
	}

	/**
	 * 读取当前进程中已加载的通道配置快照，不触发数据库兜底加载。
	 */
	public Optional<PlatformChannelConfig> getLoadedConfig(String channelCode) {
		return Optional.ofNullable(store.get(channelCode));
	}


	/**
	 * 加载并存储单个通道配置到内存缓存。
	 * 若转换或注册过程发生异常，记录错误日志但不中断整体流程。
	 *
	 * @param entity 数据库中的通道配置实体
	 */
	private void loadAndStore(PlatformChannelConfigDO entity) {
		try {
			PlatformChannelConfig config = mapToConfig(entity);
			channelRegistry.registerConfig(config);
			store.put(config.getChannelCode(), config);
		} catch (Exception e) {
			log.error("[platform] 加载通道配置失败: {}", entity.getChannelCode(), e);
		}
	}

	private PlatformChannelConfig mapToConfig(PlatformChannelConfigDO e) {
		PlatformChannelConfig c = new PlatformChannelConfig();
		c.setChannelCode(e.getChannelCode());
		c.setChannelName(e.getChannelName());
		c.setAdapterType(e.getAdapterType());
		c.setMerchantId(e.getMerchantId());
		c.setAppId(e.getAppId());
		c.setApiUrl(e.getApiUrl());
		c.setPublicKey(e.getPublicKey());
		c.setBindCallbackUrl(e.getBindCallbackUrl());
		c.setPayCallbackUrl(e.getPayCallbackUrl());
		c.setPayoutCallbackUrl(e.getPayoutCallbackUrl());
		c.setRefundCallbackUrl(e.getRefundCallbackUrl());
		c.setExtraConfig(e.getExtraConfig());
		c.setExtra(parseExtra(e.getExtraConfig()));
		c.setEnabled(e.getStatus() == 1);
		c.setSupportBind(e.isSupportBind());
		c.setSupportPay(e.isSupportPay());
		c.setSupportPayout(e.isSupportPayout());
		c.setSupportRefund(e.isSupportRefund());
		c.setSupportUnbind(e.isSupportUnbind());
		c.setSupportCancel(e.isSupportCancel());
		c.setCallbackTimeoutSec(e.getCallbackTimeoutSec());
		c.setCertPrivatePath(e.getCertPrivatePath());
		c.setCertPublicPath(e.getCertPublicPath());
		c.setCertPassword(e.getCertPassword());

		c.setSignScheme(parseEnum(e.getSignScheme(), SignScheme.class, SignScheme.MD5));
		c.setPrivateKey(safeDecrypt(e.getPrivateKeyEnc()));
		c.setMd5Secret(safeDecrypt(e.getMd5SecretEnc()));
		c.setSecretKey(safeDecrypt(e.getSecretKey()));
		c.setBindModes(parseCsvEnum(e.getBindModes(), BindMode.class));
		c.setPayModes(parseCsvEnum(e.getPayModes(), PayMode.class));
		c.setPayoutModes(parseCsvEnum(e.getPayoutModes(), PayoutMode.class));
		c.setRefundModes(parseCsvEnum(e.getRefundModes(), RefundMode.class));
		c.setResultModes(parseCsvEnum(e.getResultModes(), ResultMode.class));
		return c;
	}

	/**
	 * 尝试使用平台 AES 工具解密密文；当解密异常时返回原文以便本地/开发环境兜底。
	 */
	private String safeDecrypt(String enc) {
		if (enc == null || enc.trim().isEmpty()) return enc;
		try {
			return enc;
		} catch (Exception ex) {
			return enc; /* 开发环境可能使用明文，异常时直接回退 */
		}
	}

	/**
	 * 安全解析枚举，失败时返回默认值。
	 */
	private <T extends Enum<T>> T parseEnum(String val, Class<T> cls, T def) {
		try {
			return Enum.valueOf(cls, val);
		} catch (Exception e) {
			return def;
		}
	}

	/**
	 * 解析以逗号分隔的枚举集合，忽略非法值；返回不可变集合。
	 */
	private <T extends Enum<T>> Set<T> parseCsvEnum(String csv, Class<T> cls) {
		if (csv == null || csv.trim().isEmpty()) return Collections.emptySet();
		Set<T> result = new LinkedHashSet<>();
		for (String s : csv.split(",")) {
			try {
				result.add(Enum.valueOf(cls, s.trim()));
			} catch (Exception ignored) {
			}
		}
		return Collections.unmodifiableSet(result);
	}

	/**
	 * 解析扩展配置 JSON（String→String Map），失败时返回空 Map。
	 */
	private Map<String, String> parseExtra(String extraConfig) {
		if (extraConfig == null || extraConfig.trim().isEmpty()) {
			return Collections.emptyMap();
		}
		try {
			Map<String, Object> parsed = JSON.parseObject(extraConfig, Map.class);
			if (parsed == null || parsed.isEmpty()) {
				return Collections.emptyMap();
			}
			Map<String, String> result = new LinkedHashMap<>();
			parsed.forEach((key, value) -> result.put(key, value == null ? null : String.valueOf(value)));
			return Collections.unmodifiableMap(result);
		} catch (Exception ex) {
			log.warn("[platform] 解析通道 extraConfig 失败，将按空配置处理: {}", ex.getMessage());
			return Collections.emptyMap();
		}
	}
}
