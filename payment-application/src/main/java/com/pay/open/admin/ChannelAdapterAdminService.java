package com.pay.open.admin;

import com.pay.admin.dto.request.ChannelAdapterRequest;
import com.pay.adapter.ChannelRegistry;
import com.pay.adapter.PaymentChannelAdapter;
import com.pay.domain.enums.status.ChannelAdapterStatus;
import com.pay.domain.enums.type.ChannelAdapterSourceType;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.PluginSummaryResponse;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.service.PlatformChannelAdapterService;
import com.pay.service.PlatformChannelConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChannelAdapterAdminService {

    private final PlatformChannelAdapterService platformChannelAdapterService;
    private final PlatformChannelConfigService platformChannelConfigService;
    private final ChannelRegistry channelRegistry;

    public List<PlatformChannelAdapterDO> listAll() {
        Map<String, PlatformChannelAdapterDO> merged = new LinkedHashMap<>();
        platformChannelAdapterService.list().forEach(item -> {
            item.setRegistered(channelRegistry.containsAdapterType(item.getAdapterType()));
            merged.put(item.getAdapterType(), item);
        });

        for (PaymentChannelAdapter adapter : channelRegistry.allAdapter()) {
            PlatformChannelAdapterDO item = merged.computeIfAbsent(adapter.adapterType(), key -> {
                PlatformChannelAdapterDO created = new PlatformChannelAdapterDO();
                created.setAdapterType(adapter.adapterType());
                created.setAdapterName(adapter.adapterName());
                created.setSourceType(ChannelAdapterSourceType.RUNTIME);
                created.setStatus(ChannelAdapterStatus.LOADED);
                return created;
            });
            if (item.getAdapterName() == null || item.getAdapterName().trim().isEmpty()) {
                item.setAdapterName(adapter.adapterName());
            }
            if (item.getAdapterClassName() == null || item.getAdapterClassName().trim().isEmpty()) {
                item.setAdapterClassName(adapter.getClass().getName());
            }
            if (item.getStatus() == null) {
                item.setStatus(ChannelAdapterStatus.LOADED);
            }
            item.setRegistered(true);
        }

        return merged.values().stream()
                .sorted(Comparator.comparing(PlatformChannelAdapterDO::isRegistered).reversed()
                        .thenComparing(PlatformChannelAdapterDO::getAdapterType, Comparator.nullsLast(String::compareTo)))
                .collect(Collectors.toList());
    }

    public List<PlatformChannelAdapterDO> listPlugins() {
        return listAll().stream()
                .filter(item -> item.getSourceType() == ChannelAdapterSourceType.PLUGIN)
                .collect(Collectors.toList());
    }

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

    @Transactional
    public void create(ChannelAdapterRequest req) {
        if (platformChannelAdapterService.selectByAdapterType(req.getAdapterType()).isPresent()) {
            throw new PaymentException("DUPLICATE", "适配器已存在: " + req.getAdapterType());
        }
        PlatformChannelAdapterDO entity = new PlatformChannelAdapterDO();
        entity.setAdapterType(req.getAdapterType());
        entity.setAdapterName(req.getAdapterName());
        entity.setSourceType(ChannelAdapterSourceType.MANUAL);
        entity.setStatus(ChannelAdapterStatus.MANUAL);
        platformChannelAdapterService.save(entity);
    }
}
