package com.pay.plugin;


import com.pay.adapter.ChannelRegistry;
import com.pay.adapter.PaymentChannelAdapter;
import com.pay.admin.dto.request.ChannelAdapterRequest;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.domain.enums.status.ChannelAdapterStatus;
import com.pay.domain.enums.type.ChannelAdapterSourceType;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.PluginSummaryResponse;
import com.pay.service.PlatformChannelAdapterService;
import com.pay.service.PlatformChannelConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 适配器管理门面。
 *
 * <p>系统边界：</p>
 * <ul>
 *     <li>对数据库中的适配器元数据进行统一维护，覆盖手工录入适配器与插件扫描适配器。</li>
 *     <li>对运行时 {@link ChannelRegistry} 中的已注册适配器做只读聚合，不直接负责插件加载与卸载动作。</li>
 *     <li>对上层提供列表、汇总、创建、插件状态同步等管理能力，屏蔽数据库态与运行态的差异。</li>
 * </ul>
 *
 * <p>设计约束：</p>
 * <ul>
 *     <li>列表查询优先返回“数据库记录 + 运行时注册态”的合并视图，保证后台可同时看见已落库和仅运行时存在的适配器。</li>
 *     <li>插件扫描结果只负责刷新插件来源记录，不覆盖手工适配器记录，避免误伤人工维护数据。</li>
 *     <li>插件缺失判定同时参考扫描结果与注册中心状态，区分“目录缺失”“已卸载”“仍在运行”三类场景。</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PlatformAdapter {
	/**
	 * 适配器不存在时使用的错误码。
	 */
	private static final String ERROR_CODE_NOT_FOUND = "NOT_FOUND";
	/**
	 * 适配器重复创建时使用的错误码。
	 */
	private static final String ERROR_CODE_DUPLICATE = "DUPLICATE";
	/**
	 * 插件目录扫描不到目标适配器时的统一提示语。
	 */
	private static final String MESSAGE_PLUGIN_NOT_FOUND = "插件目录未发现该适配器";

	private final PlatformChannelAdapterService platformChannelAdapterService;
	private final PlatformChannelConfigService platformChannelConfigService;
	private final ChannelRegistry channelRegistry;

	/**
	 * 查询全部适配器，并合并数据库态与运行时注册态信息。
	 *
	 * <p>执行流程：</p>
	 * <ol>
	 *     <li>先加载数据库中已保存的适配器记录，并标记其当前是否已注册到运行时注册中心。</li>
	 *     <li>再遍历运行时注册中心中的适配器，将仅存在于内存中的适配器补齐到结果集中。</li>
	 *     <li>对运行时补齐记录补充名称、实现类、默认状态等字段，保证后台展示信息完整。</li>
	 *     <li>最后按照“已注册优先、适配器类型升序”排序返回。</li>
	 * </ol>
	 *
	 * @return 合并后的适配器列表
	 */
	public List<PlatformChannelAdapterDO> listAll() {
		// 使用 LinkedHashMap 保留插入顺序，方便后续排序时保持稳定性
		Map<String, PlatformChannelAdapterDO> merged = new LinkedHashMap<>();

		// Step 1：加载数据库中已持久化的适配器，并标记其是否已注册到运行时注册中心
		platformChannelAdapterService.list()
				.forEach(item -> {
					item.setRegistered(channelRegistry.containsAdapterType(item.getAdapterType()));
					merged.put(item.getAdapterType(), item);
				});

		// Step 2：遍历运行时注册中心，将仅存在于内存中、未入库的适配器补齐到结果集
		for (PaymentChannelAdapter adapter : channelRegistry.allAdapter()) {
			PlatformChannelAdapterDO item = merged.computeIfAbsent(adapter.adapterType(), key -> {
				// 纯运行时适配器，尚无数据库记录，构造一条临时记录
				PlatformChannelAdapterDO created = new PlatformChannelAdapterDO();
				created.setAdapterType(adapter.adapterType());
				created.setAdapterName(adapter.adapterName());
				created.setSourceType(ChannelAdapterSourceType.RUNTIME);
				created.setStatus(ChannelAdapterStatus.LOADED);
				return created;
			});
			// 补齐数据库记录中可能缺失的名称和实现类字段
			if (StringUtils.isBlank(item.getAdapterName())) {
				item.setAdapterName(adapter.adapterName());
			}
			if (StringUtils.isBlank(item.getAdapterClassName())) {
				item.setAdapterClassName(adapter.getClass().getName());
			}
			if (item.getStatus() == null) {
				item.setStatus(ChannelAdapterStatus.LOADED);
			}
			// 只要在注册中心中存在，统一标记为已注册
			item.setRegistered(true);
		}

		// Step 3：已注册优先，同等条件下按适配器类型升序排列
		return merged.values().stream()
				.sorted(Comparator.comparing(PlatformChannelAdapterDO::isRegistered).reversed()
						.thenComparing(PlatformChannelAdapterDO::getAdapterType, Comparator.nullsLast(String::compareTo)))
				.collect(Collectors.toList());
	}

	/**
	 * 查询插件来源的适配器列表。
	 *
	 * <p>执行流程：先构建完整适配器视图，再过滤出来源为插件的记录。</p>
	 *
	 * @return 插件适配器列表
	 */
	public List<PlatformChannelAdapterDO> listPlugins() {
		return listAll().stream()
				.filter(item -> item.getSourceType() == ChannelAdapterSourceType.PLUGIN)
				.collect(Collectors.toList());
	}

	/**
	 * 统计插件适配器汇总信息。
	 *
	 * <p>执行流程：</p>
	 * <ol>
	 *     <li>基于完整适配器视图遍历全部记录。</li>
	 *     <li>插件来源记录统计总数、已加载数、缺失数、已注册数。</li>
	 *     <li>手工来源记录单独统计，便于后台区分人工配置与插件配置规模。</li>
	 * </ol>
	 *
	 * @return 插件汇总信息
	 */
	public PluginSummaryResponse pluginSummary() {
		List<PlatformChannelAdapterDO> all = listAll();
		int totalPlugins = 0;
		int loadedPlugins = 0;
		int missingPlugins = 0;
		int registeredPlugins = 0;
		int manualAdapters = 0;

		for (PlatformChannelAdapterDO item : all) {
			if (item.getSourceType() == ChannelAdapterSourceType.PLUGIN) {
				totalPlugins++;
				// 统计各插件状态分布
				if (item.getStatus() == ChannelAdapterStatus.LOADED) {
					loadedPlugins++;
				}
				if (item.getStatus() == ChannelAdapterStatus.MISSING) {
					missingPlugins++;
				}
				if (item.isRegistered()) {
					registeredPlugins++;
				}
				continue;
			}
			// 手工配置的适配器单独统计，不计入插件指标
			if (item.getSourceType() == ChannelAdapterSourceType.MANUAL) {
				manualAdapters++;
			}
		}

		return PluginSummaryResponse.builder()
				.totalPlugins(totalPlugins)
				.loadedPlugins(loadedPlugins)
				.missingPlugins(missingPlugins)
				.registeredPlugins(registeredPlugins)
				.manualAdapters(manualAdapters)
				.build();
	}

	/**
	 * 按适配器类型查询持久化记录。
	 *
	 * @param adapterType 适配器类型
	 * @return 适配器记录，不存在时返回空
	 */
	public Optional<PlatformChannelAdapterDO> findByAdapterType(String adapterType) {
		return platformChannelAdapterService.selectByAdapterType(adapterType);
	}

	/**
	 * 判断指定适配器是否存在启用中的通道配置。
	 *
	 * <p>该判断用于识别适配器是否已经被业务配置实际引用。</p>
	 *
	 * @param adapterType 适配器类型
	 * @return 存在启用配置时返回 {@code true}
	 */
	public boolean hasEnabledChannelConfig(String adapterType) {
		return platformChannelConfigService.list().stream()
				.anyMatch(item -> StringUtils.equals(item.getAdapterType(), adapterType) && item.getStatus() == 1);
	}

	/**
	 * 创建手工维护的适配器记录。
	 *
	 * <p>执行流程：</p>
	 * <ol>
	 *     <li>先按适配器类型做唯一性校验，避免重复录入。</li>
	 *     <li>创建来源为手工维护、状态为手工维护的适配器元数据。</li>
	 *     <li>仅写入数据库，不自动注册到运行时。</li>
	 * </ol>
	 *
	 * @param req 创建请求
	 */
	@Transactional
	public void create(ChannelAdapterRequest req) {
		if (platformChannelAdapterService.selectByAdapterType(req.getAdapterType()).isPresent()) {
			throw new PaymentException(ERROR_CODE_DUPLICATE, "适配器已存在: " + req.getAdapterType());
		}
		PlatformChannelAdapterDO entity = new PlatformChannelAdapterDO();
		entity.setAdapterType(req.getAdapterType());
		entity.setAdapterName(req.getAdapterName());
		entity.setSourceType(ChannelAdapterSourceType.MANUAL);
		entity.setStatus(ChannelAdapterStatus.MANUAL);
		platformChannelAdapterService.save(entity);
	}

	/**
	 * 根据插件扫描结果新增或更新插件适配器记录。
	 *
	 * <p>处理逻辑：</p>
	 * <ul>
	 *     <li>扫描结果为空时按空列表处理，仅代表本轮没有发现可写入的插件记录。</li>
	 *     <li>新发现的适配器直接按插件来源落库，并记录本次扫描时间。</li>
	 *     <li>已存在的适配器仅刷新插件相关元数据，不重置手工补充的非空名称。</li>
	 *     <li>状态缺省时默认视为已加载，便于与插件扫描成功场景保持一致。</li>
	 * </ul>
	 *
	 * @param adapters 插件扫描结果
	 * @param scanTime 本次扫描时间
	 */
	@Transactional
	public void upsertPluginAdapters(List<PlatformChannelAdapterDO> adapters, LocalDateTime scanTime) {
		List<PlatformChannelAdapterDO> pluginRecords = adapters == null ? java.util.Collections.emptyList() : adapters;
		// 预加载数据库中所有已有记录，避免逐条查询
		Map<String, PlatformChannelAdapterDO> existingMap = new HashMap<>();
		platformChannelAdapterService.list()
				.forEach(item -> existingMap.put(item.getAdapterType(), item));

		for (PlatformChannelAdapterDO adapter : pluginRecords) {
			// 跳过适配器类型为空的非法记录
			if (StringUtils.isBlank(adapter.getAdapterType())) {
				continue;
			}
			PlatformChannelAdapterDO existing = existingMap.get(adapter.getAdapterType());
			if (existing == null) {
				// 首次扫描到：直接入库，标记为插件来源
				adapter.setSourceType(ChannelAdapterSourceType.PLUGIN);
				adapter.setLastScanAt(scanTime);
				platformChannelAdapterService.save(adapter);
				continue;
			}

			// 已存在记录：刷新插件元数据，名称不覆盖非空已有值
			existing.setAdapterName(defaultIfBlank(adapter.getAdapterName(), existing.getAdapterName()));
			existing.setSourceType(ChannelAdapterSourceType.PLUGIN);
			existing.setAdapterClassName(adapter.getAdapterClassName());
			existing.setJarFileName(adapter.getJarFileName());
			existing.setJarFilePath(adapter.getJarFilePath());
			existing.setPluginVersion(adapter.getPluginVersion());
			existing.setJarFingerprint(adapter.getJarFingerprint());
			// status 为空时默认视为已加载
			existing.setStatus(adapter.getStatus() == null ? ChannelAdapterStatus.LOADED : adapter.getStatus());
			existing.setLastScanAt(scanTime);
			existing.setLoadedAt(adapter.getLoadedAt());
			existing.setLastErrorMessage(adapter.getLastErrorMessage());
			platformChannelAdapterService.updateById(existing);
		}
	}

	/**
	 * 将本轮扫描未发现的插件适配器标记为缺失或保留现状。
	 *
	 * <p>处理逻辑：</p>
	 * <ul>
	 *     <li>扫描结果中已包含的适配器跳过，不做额外处理。</li>
	 *     <li>已明确为卸载状态的记录仅刷新扫描时间，保留卸载语义。</li>
	 *     <li>虽然本轮未扫描到，但运行时注册中心仍存在的适配器，视为当前仍已加载，避免误判为缺失。</li>
	 *     <li>既未扫描到、运行时也不存在的插件适配器，标记为缺失并写入统一错误提示。</li>
	 * </ul>
	 *
	 * @param scannedAdapterTypes 本轮扫描到的适配器类型集合
	 * @param scanTime 本次扫描时间
	 */
	@Transactional
	public void markMissingPluginAdapters(Set<String> scannedAdapterTypes, LocalDateTime scanTime) {
		Set<String> scannedTypes = scannedAdapterTypes == null ? java.util.Collections.emptySet() : scannedAdapterTypes;
		for (PlatformChannelAdapterDO existing : platformChannelAdapterService.selectBySourceType(ChannelAdapterSourceType.PLUGIN)) {
			// 本轮已扫描到的适配器，无需额外处理
			if (scannedTypes.contains(existing.getAdapterType())) {
				continue;
			}
			// 更新扫描时间，供后续查看最近一次扫描时间
			existing.setLastScanAt(scanTime);
			if (existing.getStatus() == ChannelAdapterStatus.UNLOADED) {
				// 已主动卸载的适配器，保留卸载语义，仅刷新扫描时间
				platformChannelAdapterService.updateById(existing);
				continue;
			}
			if (channelRegistry.containsAdapterType(existing.getAdapterType())) {
				// 目录未扫描到，但运行时注册中心仍存在 → 视为仍已加载，避免误判缺失
				existing.setStatus(ChannelAdapterStatus.LOADED);
				existing.setLastErrorMessage(null);
				platformChannelAdapterService.updateById(existing);
				continue;
			}
			// 目录和运行时均不存在 → 标记缺失
			existing.setStatus(ChannelAdapterStatus.MISSING);
			existing.setLastErrorMessage(MESSAGE_PLUGIN_NOT_FOUND);
			platformChannelAdapterService.updateById(existing);
		}
	}

	/**
	 * 将插件适配器标记为已卸载。
	 *
	 * <p>该方法用于插件卸载成功或主动停用后的状态落库，不修改来源类型，仅刷新状态、扫描时间和错误信息。</p>
	 *
	 * @param adapterType 适配器类型
	 * @param operateTime 操作时间
	 * @param message 卸载说明
	 */
	@Transactional
	public void markPluginUnloaded(String adapterType, LocalDateTime operateTime, String message) {
		PlatformChannelAdapterDO entity = platformChannelAdapterService.selectByAdapterType(adapterType)
				.orElseThrow(() -> new PaymentException(ERROR_CODE_NOT_FOUND, "插件适配器不存在: " + adapterType));
		entity.setStatus(ChannelAdapterStatus.UNLOADED);
		entity.setLastScanAt(operateTime);
		entity.setLastErrorMessage(message);
		platformChannelAdapterService.updateById(entity);
	}

	/**
	 * 将插件适配器标记为缺失。
	 *
	 * <p>该方法用于插件扫描或加载失败后的状态落库，保留最后一次异常信息，便于后台排查。</p>
	 *
	 * @param adapterType 适配器类型
	 * @param operateTime 操作时间
	 * @param message 缺失或失败原因
	 */
	@Transactional
	public void markPluginMissing(String adapterType, LocalDateTime operateTime, String message) {
		PlatformChannelAdapterDO entity = platformChannelAdapterService.selectByAdapterType(adapterType)
				.orElseThrow(() -> new PaymentException(ERROR_CODE_NOT_FOUND, "插件适配器不存在: " + adapterType));
		entity.setStatus(ChannelAdapterStatus.MISSING);
		entity.setLastScanAt(operateTime);
		entity.setLastErrorMessage(message);
		platformChannelAdapterService.updateById(entity);
	}

	/**
	 * 在字符串为空白时回退到默认值。
	 *
	 * <p>用于合并插件扫描信息时保留已有非空字段，避免被空值覆盖。</p>
	 *
	 * @param value 当前值
	 * @param fallback 回退值
	 * @return 当前值非空白时返回当前值，否则返回回退值
	 */
	private String defaultIfBlank(String value, String fallback) {
		return StringUtils.isNotBlank(value) ? value : fallback;
	}
}
