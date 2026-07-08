package com.pay.open.admin;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.google.common.collect.ImmutableList;
import com.pay.admin.dto.request.RouteConfigRequest;
import com.pay.domain.entity.PlatformBillRouteConfigDO;
import com.pay.domain.entity.PlatformBindRouteConfigDO;
import com.pay.domain.entity.PlatformChannelConfigDO;
import com.pay.domain.entity.PlatformPayoutConfigDO;
import com.pay.domain.enums.mode.BindMode;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.BindRouteConfigResponse;
import com.pay.open.admin.dto.response.RouteConfigResponse;
import com.pay.service.PlatformBillRouteConfigService;
import com.pay.service.PlatformBindRouteConfigService;
import com.pay.service.PlatformChannelConfigService;
import com.pay.service.PlatformPayoutConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class RouteAdminService {

    private final PlatformBillRouteConfigService platformBillRouteConfigService;
    private final PlatformBindRouteConfigService platformBindRouteConfigService;
    private final PlatformChannelConfigService platformChannelConfigService;
    private final PlatformPayoutConfigService platformPayoutConfigService;

    public List<RouteConfigResponse> listRoutes() {
        Map<String, List<PlatformBillRouteConfigDO>> grouped = platformBillRouteConfigService.selectAllOrderByBillType().stream()
                .collect(Collectors.groupingBy(PlatformBillRouteConfigDO::getBillType));

        return grouped.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> {
                    List<PlatformBillRouteConfigDO> routes = entry.getValue();
                    PlatformBillRouteConfigDO latest = routes.stream()
                            .max(Comparator.comparing(PlatformBillRouteConfigDO::getUpdatedAt,
                                    Comparator.nullsLast(Comparator.naturalOrder())))
                            .orElse(routes.get(0));

                    RouteConfigResponse response = new RouteConfigResponse();
                    response.setBillType(entry.getKey());
                    response.setBillTypeDesc(latest.getBillTypeDesc());
                    response.setChannelCodes(routes.stream()
                            .map(PlatformBillRouteConfigDO::getChannelCode)
                            .collect(Collectors.toList()));
                    response.setUpdatedBy(latest.getUpdatedBy());
                    response.setUpdatedAt(latest.getUpdatedAt());
                    return response;
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public void createRoute(String billType, String billTypeDesc, List<RouteConfigRequest.RouteRuleItem> routeItems, String operator) {
        String normalizedBillType = normalizeBillType(billType);
        String normalizedBillTypeDesc = normalizeBillTypeDesc(billTypeDesc);
        List<RouteConfigRequest.RouteRuleItem> normalizedRouteItems = normalizeRouteItems(routeItems);
        if (!platformBillRouteConfigService.selectByBillType(normalizedBillType).isEmpty()) {
            throw new PaymentException("DUPLICATE", "账单类型路由已存在: " + normalizedBillType);
        }
        insertBillRoutes(normalizedBillType, normalizedBillTypeDesc, normalizedRouteItems, operator);
    }

    @Transactional
    public void updateRoute(String billType, String billTypeDesc, List<RouteConfigRequest.RouteRuleItem> routeItems, String operator) {
        String normalizedBillType = normalizeBillType(billType);
        String normalizedBillTypeDesc = normalizeBillTypeDesc(billTypeDesc);
        List<RouteConfigRequest.RouteRuleItem> normalizedRouteItems = normalizeRouteItems(routeItems);
        if (platformBillRouteConfigService.selectByBillType(normalizedBillType).isEmpty()) {
            throw new PaymentException("NOT_FOUND", "路由不存在: " + normalizedBillType);
        }
        platformBillRouteConfigService.deleteByBillType(normalizedBillType);
        insertBillRoutes(normalizedBillType, normalizedBillTypeDesc, normalizedRouteItems, operator);
    }

    @Transactional
    public void deleteRoute(String billType) {
        platformBillRouteConfigService.deleteByBillType(normalizeBillType(billType));
    }

    public String getPayoutChannel() {
        return platformPayoutConfigService.selectByKey("GLOBAL_PAYOUT")
                .map(PlatformPayoutConfigDO::getChannelCode)
                .orElse(null);
    }

    public List<BindRouteConfigResponse> listBindRoutes() {
        List<PlatformBindRouteConfigDO> bindRoutes = platformBindRouteConfigService.selectAllOrderBySort();
        Map<String, PlatformChannelConfigDO> channelConfigByChannelCode = loadChannelConfigByChannelCode(bindRoutes);
        return bindRoutes.stream()
                .map(entity -> toBindRouteResponse(entity, channelConfigByChannelCode.get(entity.getChannelCode())))
                .collect(Collectors.toList());
    }

    @Transactional
    public void createBindRoute(String channelCode, String operator) {
        ensureChannelExists(channelCode);
        if (platformBindRouteConfigService.selectByChannelCode(channelCode).isPresent()) {
            throw new PaymentException("DUPLICATE", "绑卡通道已存在: " + channelCode);
        }
        Integer maxSort = platformBindRouteConfigService.selectMaxSort();

        PlatformBindRouteConfigDO entity = new PlatformBindRouteConfigDO();
        entity.setChannelCode(channelCode);
        entity.setStatus(1);
        entity.setSort((maxSort == null ? 0 : maxSort) + 1);
        entity.setUpdatedBy(operator);
        platformBindRouteConfigService.save(entity);
    }

    @Transactional
    public void updateBindRouteStatus(String channelCode, boolean enabled, String operator) {
        PlatformBindRouteConfigDO entity = platformBindRouteConfigService.selectByChannelCode(channelCode)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "绑卡通道不存在: " + channelCode));
        entity.setStatus(enabled ? 1 : 0);
        entity.setUpdatedBy(operator);
        platformBindRouteConfigService.updateByChannelCode(entity);
    }

    @Transactional
    public void deleteBindRoute(String channelCode) {
        platformBindRouteConfigService.selectByChannelCode(channelCode)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "绑卡通道不存在: " + channelCode));
        platformBindRouteConfigService.removeById(channelCode);
        normalizeBindRouteSorts("admin");
    }

    @Transactional
    public void sortBindRoutes(List<String> channelCodes, String operator) {
        List<PlatformBindRouteConfigDO> currentConfigs = platformBindRouteConfigService.selectAllOrderBySort();
        if (currentConfigs.isEmpty()) {
            return;
        }

        List<String> currentCodes = currentConfigs.stream()
                .map(PlatformBindRouteConfigDO::getChannelCode)
                .collect(Collectors.toList());
        if (channelCodes == null || channelCodes.size() != currentCodes.size()) {
            throw new PaymentException("INVALID_PARAM", "排序列表数量不正确");
        }

        Set<String> incomingSet = new HashSet<>(channelCodes);
        if (incomingSet.size() != channelCodes.size() || !incomingSet.containsAll(currentCodes) || !currentCodes.containsAll(incomingSet)) {
            throw new PaymentException("INVALID_PARAM", "排序列表包含非法通道");
        }

        for (int i = 0; i < channelCodes.size(); i++) {
            String currentChannelCode = channelCodes.get(i);
            PlatformBindRouteConfigDO entity = platformBindRouteConfigService.selectByChannelCode(currentChannelCode)
                    .orElseThrow(() -> new PaymentException("NOT_FOUND", "绑卡通道不存在: " + currentChannelCode));
            entity.setSort(i + 1);
            entity.setUpdatedBy(operator);
            platformBindRouteConfigService.updateByChannelCode(entity);
        }
    }

    @Transactional
    public void updatePayoutChannel(String channelCode, String operator) {
        PlatformPayoutConfigDO entity = new PlatformPayoutConfigDO();
        entity.setConfigKey("GLOBAL_PAYOUT");
        entity.setChannelCode(channelCode);
        entity.setUpdatedBy(operator);
        platformPayoutConfigService.upsert(entity);
    }

    private BindRouteConfigResponse toBindRouteResponse(PlatformBindRouteConfigDO entity, PlatformChannelConfigDO channelConfig) {
        BindRouteConfigResponse response = new BindRouteConfigResponse();
        response.setChannelCode(entity.getChannelCode());
        response.setChannelName(channelConfig == null ? null : channelConfig.getChannelName());
        response.setSupportBindModes(channelConfig == null ? ImmutableList.of() : parseBindModes(channelConfig.getBindModes()));
        response.setEnabled(entity.getStatus() != null && entity.getStatus() == 1);
        response.setSort(entity.getSort());
        response.setUpdatedBy(entity.getUpdatedBy());
        response.setUpdatedAt(entity.getUpdatedAt());
        return response;
    }

    private Map<String, PlatformChannelConfigDO> loadChannelConfigByChannelCode(List<PlatformBindRouteConfigDO> bindRoutes) {
        List<String> channelCodes = bindRoutes.stream()
                .map(PlatformBindRouteConfigDO::getChannelCode)
                .distinct()
                .collect(Collectors.toList());
        if (channelCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        return platformChannelConfigService.list(Wrappers.<PlatformChannelConfigDO>lambdaQuery()
                        .in(PlatformChannelConfigDO::getChannelCode, channelCodes))
                .stream()
                .collect(Collectors.toMap(PlatformChannelConfigDO::getChannelCode, entity -> entity));
    }

    private void ensureChannelExists(String channelCode) {
        platformChannelConfigService.selectByChannelCode(channelCode)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "通道不存在: " + channelCode));
    }

    private List<BindMode> parseBindModes(String csv) {
        if (csv == null || csv.trim().isEmpty()) {
            return ImmutableList.of();
        }
        return java.util.Arrays.stream(csv.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(BindMode::valueOf)
                .collect(Collectors.toList());
    }

    private String normalizeBillType(String billType) {
        if (billType == null || billType.trim().isEmpty()) {
            throw new PaymentException("INVALID_PARAM", "账单类型不能为空");
        }
        return billType.trim();
    }

    private String normalizeBillTypeDesc(String billTypeDesc) {
        if (billTypeDesc == null || billTypeDesc.trim().isEmpty()) {
            return null;
        }
        return billTypeDesc.trim();
    }

    private List<RouteConfigRequest.RouteRuleItem> normalizeRouteItems(List<RouteConfigRequest.RouteRuleItem> routeItems) {
        List<RouteConfigRequest.RouteRuleItem> normalized = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        List<RouteConfigRequest.RouteRuleItem> source = routeItems == null ? ImmutableList.of() : routeItems;
        for (RouteConfigRequest.RouteRuleItem item : source) {
            if (item == null || item.getChannelCode() == null || item.getChannelCode().trim().isEmpty()) {
                continue;
            }
            String channelCode = item.getChannelCode().trim();
            if (!seen.add(channelCode)) {
                continue;
            }
            ensureChannelExists(channelCode);
            RouteConfigRequest.RouteRuleItem normalizedItem = new RouteConfigRequest.RouteRuleItem();
            normalizedItem.setChannelCode(channelCode);
            normalized.add(normalizedItem);
        }
        if (normalized.isEmpty()) {
            throw new PaymentException("INVALID_PARAM", "路由通道不能为空");
        }
        return normalized;
    }

    private void insertBillRoutes(String billType, String billTypeDesc, List<RouteConfigRequest.RouteRuleItem> routeItems, String operator) {
        int routeOrder = 1;
        for (RouteConfigRequest.RouteRuleItem item : routeItems) {
            PlatformBillRouteConfigDO entity = new PlatformBillRouteConfigDO();
            entity.setBillType(billType);
            entity.setBillTypeDesc(billTypeDesc);
            entity.setChannelCode(item.getChannelCode());
            entity.setSort(routeOrder++);
            entity.setUpdatedBy(operator);
            platformBillRouteConfigService.save(entity);
        }
        log.info("[RouteConfigService] Route updated: {} -> {}", billType,
                routeItems.stream().map(RouteConfigRequest.RouteRuleItem::getChannelCode).collect(Collectors.toList()));
    }

    private void normalizeBindRouteSorts(String operator) {
        List<PlatformBindRouteConfigDO> list = platformBindRouteConfigService.selectAllOrderBySort();
        for (int i = 0; i < list.size(); i++) {
            PlatformBindRouteConfigDO entity = list.get(i);
            entity.setSort(i + 1);
            entity.setUpdatedBy(operator);
            platformBindRouteConfigService.updateByChannelCode(entity);
        }
    }
}
