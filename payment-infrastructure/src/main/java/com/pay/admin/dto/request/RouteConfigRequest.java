package com.pay.admin.dto.request;

import lombok.Data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Data
public class RouteConfigRequest {
    private String billType;
    private String billTypeDesc;
    private String channelCode;
    private List<String> channelCodes = Collections.emptyList();
    private List<RouteRuleItem> routeItems = Collections.emptyList();

    public List<RouteRuleItem> resolveRouteItems() {
        if (routeItems != null && !routeItems.isEmpty()) {
            return routeItems;
        }
        List<RouteRuleItem> items = new ArrayList<>();
        List<String> codes = channelCodes != null && !channelCodes.isEmpty()
                ? channelCodes
                : (channelCode == null ? Collections.emptyList() : Collections.singletonList(channelCode));
        for (String code : codes) {
            RouteRuleItem item = new RouteRuleItem();
            item.setChannelCode(code);
            items.add(item);
        }
        return items;
    }

    @Data
    public static class RouteRuleItem {
        private String channelCode;
    }
}
