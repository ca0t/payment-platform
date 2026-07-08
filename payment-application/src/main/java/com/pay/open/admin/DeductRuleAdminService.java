package com.pay.open.admin;

import com.pay.admin.dto.request.DeductRuleConfigRequest;
import com.pay.domain.entity.PlatformDeductRuleConfigDO;
import com.pay.exception.PaymentException;
import com.pay.open.admin.dto.response.DeductRuleConfigResponse;
import com.pay.service.PlatformChannelConfigService;
import com.pay.service.PlatformDeductRuleConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeductRuleAdminService {

    private final PlatformDeductRuleConfigService platformDeductRuleConfigService;
    private final PlatformChannelConfigService platformChannelConfigService;

    public List<DeductRuleConfigResponse> listRules() {
        return platformDeductRuleConfigService.selectAllOrderByChannelCode().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void upsertRule(DeductRuleConfigRequest request, String operator) {
        String channelCode = normalizeChannelCode(request.getChannelCode());
        validatePositiveLimit(request.getDailyLimit(), "单笔账单日可以扣款次数");
        validatePositiveLimit(request.getDailyFailLimit(), "单笔账单日扣款失败最大次数");
        validatePositiveLimit(request.getMonthlyLimit(), "单笔账单月可以扣款次数");
        validatePositiveLimit(request.getMonthlyFailLimit(), "单笔账单月扣款失败最大次数");

        java.util.Optional<PlatformDeductRuleConfigDO> existing = platformDeductRuleConfigService.selectByChannelCode(channelCode);
        PlatformDeductRuleConfigDO entity = existing.orElse(new PlatformDeductRuleConfigDO());
        entity.setChannelCode(channelCode);
        entity.setDailyLimit(request.getDailyLimit());
        entity.setDailyFailLimit(request.getDailyFailLimit());
        entity.setMonthlyLimit(request.getMonthlyLimit());
        entity.setMonthlyFailLimit(request.getMonthlyFailLimit());
        entity.setSupportForceDeduct(Boolean.TRUE.equals(request.getSupportForceDeduct()));
        entity.setUpdatedBy(operator);

        if (existing.isPresent()) {
            platformDeductRuleConfigService.updateById(entity);
        } else {
            platformDeductRuleConfigService.save(entity);
        }
        log.info("[platform][代扣规则] 保存代扣规则: {}", channelCode);
    }

    @Transactional
    public void deleteRule(String channelCode) {
        String normalizedChannelCode = normalizeChannelCode(channelCode);
        if (platformDeductRuleConfigService.deleteByChannelCode(normalizedChannelCode) == 0) {
            throw new PaymentException("NOT_FOUND", "代扣规则不存在: " + normalizedChannelCode);
        }
        log.info("[platform][代扣规则] 删除代扣规则: {}", normalizedChannelCode);
    }

    private DeductRuleConfigResponse toResponse(PlatformDeductRuleConfigDO entity) {
        DeductRuleConfigResponse response = new DeductRuleConfigResponse();
        response.setChannelCode(entity.getChannelCode());
        response.setDailyLimit(entity.getDailyLimit());
        response.setDailyFailLimit(entity.getDailyFailLimit());
        response.setMonthlyLimit(entity.getMonthlyLimit());
        response.setMonthlyFailLimit(entity.getMonthlyFailLimit());
        response.setSupportForceDeduct(Boolean.TRUE.equals(entity.getSupportForceDeduct()));
        response.setUpdatedBy(entity.getUpdatedBy());
        response.setUpdatedAt(entity.getUpdatedAt());
        return response;
    }

    private String normalizeChannelCode(String channelCode) {
        if (channelCode == null || channelCode.trim().isEmpty()) {
            throw new PaymentException("INVALID_PARAM", "支付通道不能为空");
        }
        String normalized = channelCode.trim();
        platformChannelConfigService.selectByChannelCode(normalized)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "通道不存在: " + normalized));
        return normalized;
    }

    private void validatePositiveLimit(Integer value, String fieldName) {
        if (value != null && value <= 0) {
            throw new PaymentException("INVALID_PARAM", fieldName + " 必须大于 0");
        }
    }
}
