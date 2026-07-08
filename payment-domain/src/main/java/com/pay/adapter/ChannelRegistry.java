package com.pay.adapter;

import com.pay.channel.*;
import com.pay.config.PlatformChannelConfig;
import com.pay.domain.enums.mode.PayMode;
import com.pay.exception.ChannelNotFoundException;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 通道注册中心。
 * <p>
 * 职责：
 * - 启动时收集并注册所有 {@link PaymentChannelAdapter} 实现
 * - 提供运行时的通道配置注册/注销能力（用于热加载或插件化）
 * - 提供基于能力的查询与查找工具方法
 * </p>
 */
@Slf4j
@Component
public class ChannelRegistry {

	/**
	 * adapterType → Adapter 实现（一种 SDK 只有一个实现类）
	 */
	private final Map<String, PaymentChannelAdapter> adapterMap = new ConcurrentHashMap<>();

	/**
	 * channelCode → ChannelConfig（一个商户一条记录）
	 */
	private final Map<String, PlatformChannelConfig> configMap = new ConcurrentHashMap<>();

	/**
	 * Spring 自动注入所有 {@link PaymentChannelAdapter} 实现 Bean，完成注册。
	 *
	 * @param adapters 框架扫描到的所有适配器实现
	 */
	public ChannelRegistry(List<PaymentChannelAdapter> adapters) {
		adapters.forEach(this::register);
		log.info("[platform] 通道注册中心初始化完成，共 {} 个通道：{}", adapterMap.size(), adapterMap.keySet());
	}

	/**
	 * 注册通道适配器（热插拔/SPI 加载时调用）。
	 *
	 * @param adapter 适配器实例
	 */
	public void register(PaymentChannelAdapter adapter) {
		PaymentChannelAdapter previous = adapterMap.put(adapter.adapterType(), adapter);
		if (previous == null) {
			log.info("[platform] 通道适配器已注册: {}", adapter.adapterType());
			return;
		}
		log.warn("[platform] 通道适配器已覆盖: adapterType={}, old={}, new={}",
				adapter.adapterType(),
				previous.getClass().getName(),
				adapter.getClass().getName());
	}

	/**
	 * 判断是否已存在某适配器类型。
	 *
	 * @param adapterType 适配器类型标识
	 * @return true 表示已存在
	 */
	public boolean containsAdapterType(String adapterType) {
		return adapterMap.containsKey(adapterType);
	}

	/**
	 * 注销一个适配器类型。
	 *
	 * @param adapterType 适配器类型标识
	 * @return true 表示本次确实移除；false 表示原本不存在
	 */
	public boolean unregisterAdapterType(String adapterType) {
		PaymentChannelAdapter removed = adapterMap.remove(adapterType);
		if (removed != null) {
			log.info("[platform] 通道适配器已卸载: {}", adapterType);
			return true;
		}
		log.info("[platform] 通道适配器不存在，无需卸载: {}", adapterType);
		return false;
	}

	/**
	 * 注册或更新一个通道配置（热加载时调用）。
	 *
	 * @param config 通道配置
	 * @throws ChannelNotFoundException 当配置引用的适配器类型不存在时抛出
	 */
	public void registerConfig(PlatformChannelConfig config) {
		if (!adapterMap.containsKey(config.getAdapterType())) {
			throw new ChannelNotFoundException("未找到适配器类型: " + config.getAdapterType());
		}
		configMap.put(config.getChannelCode(), config);
		log.info("通道注册成功: channelCode={}, adapterType={}", config.getChannelCode(), config.getAdapterType());
	}

	/**
	 * 注销一个通道配置（热卸载时调用）。
	 *
	 * @param channelCode 通道编码
	 */
	public void unregister(String channelCode) {
		PlatformChannelConfig removed = configMap.remove(channelCode);
		if (removed != null) {
			log.info("[platform] 已注销通道: {}", channelCode);
		}
		log.info("[platform] 适配器通道已注销: {}", channelCode);
	}

	/**
	 * 核心方法：根据通道编码同时获取适配器与配置。
	 *
	 * @param channelCode 通道编码
	 * @return 绑定了配置的适配器包装对象
	 * @throws ChannelNotFoundException 当通道或对应适配器不存在时抛出
	 */
	public AdapterWithConfig get(String channelCode) {
		PlatformChannelConfig config = configMap.get(channelCode);
		if (config == null) {
			throw new ChannelNotFoundException("Channel not found: " + channelCode);
		}
		PaymentChannelAdapter adapter = adapterMap.get(config.getAdapterType());
		if (adapter == null) {
			throw new ChannelNotFoundException("[platform] 通道适配器不存在: " + config.getAdapterType());
		}
		return new AdapterWithConfig(adapter, config);
	}


	/**
	 * 判断通道是否存在。
	 *
	 * @param channelCode 通道编码
	 * @return true 表示存在
	 */
	public boolean exists(String channelCode) {
		return configMap.containsKey(channelCode);
	}

	/**
	 * 获取已注册的全部适配器实例。
	 *
	 * @return 适配器集合（去重后）
	 */
	public Collection<PaymentChannelAdapter> allAdapter() {
		return adapterMap.values();
	}


	/**
	 * 判断通道是否已注册。
	 *
	 * @param channelCode 通道编码
	 * @return true 表示已注册
	 */
	public boolean contains(String channelCode) {
		return configMap.containsKey(channelCode);
	}

	/**
	 * 查找支持指定支付模式的所有适配器。
	 * 说明：按已注册的通道配置计算真实能力，再去重映射成适配器，避免 capability(null) 带来的误判。
	 *
	 * @param payMode 目标支付模式
	 * @return 支持该支付模式的适配器列表（按 adapterType 去重）
	 */
	public List<PaymentChannelAdapter> findByPayMode(PayMode payMode) {
		return configMap.values().stream()
				.filter(Objects::nonNull)
				.filter(config -> {
					PaymentChannelAdapter adapter = adapterMap.get(config.getAdapterType());
					return adapter != null && adapter.capability(config).supportsPayMode(payMode);
				})
				.map(config -> adapterMap.get(config.getAdapterType()))
				.filter(Objects::nonNull)
				.collect(Collectors.toMap(
						PaymentChannelAdapter::adapterType,
						adapter -> adapter,
						(left, right) -> left,
						LinkedHashMap::new
				))
				.values().stream()
				.collect(Collectors.toList());
	}

	/**
	 * 查找支持代付的所有适配器。
	 * 说明：按已注册配置计算能力，并按 adapterType 去重。
	 *
	 * @return 支持代付能力的适配器列表
	 */
	public List<PaymentChannelAdapter> findPayoutSupported() {
		return configMap.values().stream()
				.filter(Objects::nonNull)
				.filter(config -> {
					PaymentChannelAdapter adapter = adapterMap.get(config.getAdapterType());
					return adapter != null && adapter.capability(config).isSupportPayout();
				})
				.map(config -> adapterMap.get(config.getAdapterType()))
				.filter(Objects::nonNull)
				.collect(Collectors.toMap(
						PaymentChannelAdapter::adapterType,
						adapter -> adapter,
						(left, right) -> left,
						LinkedHashMap::new
				))
				.values().stream()
				.collect(Collectors.toList());
	}

	/**
	 * 获取所有已注册通道的能力声明。
	 *
	 * @return Map，key 为 channelCode，value 为能力声明
	 */
	public Map<String, ChannelCapability> getAllCapabilities() {
		return configMap.values().stream()
				.filter(Objects::nonNull)
				.filter(config -> adapterMap.containsKey(config.getAdapterType()))
				.collect(Collectors.toMap(
						PlatformChannelConfig::getChannelCode,
						config -> adapterMap.get(config.getAdapterType()).capability(config),
						(left, right) -> right,
						LinkedHashMap::new
				));
	}


	/**
	 * 适配器与配置的组合包装，便于调用侧携带配置计算能力或发起操作。
	 */
	@Getter
	public static class AdapterWithConfig {
		private final PaymentChannelAdapter adapter;
		private final PlatformChannelConfig config;

		/**
		 * 构造器。
		 *
		 * @param adapter 适配器实例
		 * @param config  该适配器对应的通道配置
		 */
		public AdapterWithConfig(PaymentChannelAdapter adapter, PlatformChannelConfig config) {
			this.adapter = adapter;
			this.config = config;
		}

		/**
		 * 基于当前配置计算通道能力。
		 *
		 * @return 能力声明
		 */
		public ChannelCapability capability() {
			return adapter.capability(config);
		}
	}
}
