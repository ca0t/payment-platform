package com.pay.open.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.google.common.collect.ImmutableList;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.mapper.PlatformOpLogMapper;
import com.pay.service.PlatformOpLogService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class OrderOpLogSupport {

    private final PlatformOpLogService platformOpLogService;

    public List<PlatformOpLogDO> queryByBizNos(String... bizNos) {
        LinkedHashSet<String> distinctBizNos = new LinkedHashSet<>();
        if (bizNos != null) {
            for (String bizNo : bizNos) {
                if (StringUtils.isNotBlank(bizNo)) {
                    distinctBizNos.add(bizNo);
                }
            }
        }
        if (distinctBizNos.isEmpty()) {
            return ImmutableList.of();
        }
        return platformOpLogService.list(
                        new LambdaQueryWrapper<PlatformOpLogDO>()
                                .in(PlatformOpLogDO::getBizNo, distinctBizNos)
                                .last("ORDER BY created_at DESC"))
                .stream()
                .collect(Collectors.toList());
    }
}
