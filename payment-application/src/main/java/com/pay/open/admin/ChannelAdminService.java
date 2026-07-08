package com.pay.open.admin;

import com.pay.admin.dto.request.ChannelConfigRequest;
import com.pay.adapter.ChannelRegistry;
import com.pay.config.PlatformChannelConfig;
import com.pay.config.PlatformChannelConfigHolder;
import com.pay.domain.entity.PlatformChannelConfigDO;
import com.pay.exception.PaymentException;
import com.pay.open.admin.convert.ChannelConfigAdminMapper;
import com.pay.open.admin.dto.response.ChannelConfigResponse;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChannelAdminService {

    private final com.pay.service.PlatformChannelConfigService platformChannelConfigService;
    private final PlatformChannelConfigHolder configHolder;
    private final ChannelRegistry channelRegistry;
    private final ChannelConfigAdminMapper channelConfigAdminMapper;

    public List<ChannelConfigResponse> listAll() {
        return platformChannelConfigService.list().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public ChannelConfigResponse getDetail(String channelCode) {
        PlatformChannelConfigDO entity = platformChannelConfigService.selectByChannelCode(channelCode)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "通道不存在: " + channelCode));
        ChannelConfigResponse response = toResponse(entity);
        response.setBindCallbackUrl(entity.getBindCallbackUrl());
        response.setPayCallbackUrl(entity.getPayCallbackUrl());
        response.setPayoutCallbackUrl(entity.getPayoutCallbackUrl());
        response.setRefundCallbackUrl(entity.getRefundCallbackUrl());
        response.setExtraConfig(entity.getExtraConfig());
        response.setSecretKey(entity.getSecretKey());
        response.setPublicKey(entity.getPublicKey());
        response.setPrivateKey(entity.getPrivateKeyEnc());
        response.setMd5Secret(entity.getMd5SecretEnc());
        response.setCertPublicPath(entity.getCertPublicPath());
        response.setCertPrivatePath(entity.getCertPrivatePath());
        response.setCertPassword(entity.getCertPassword());
        response.setPrivateKeyConfigured(StringUtils.isNotBlank(entity.getPrivateKeyEnc()));
        response.setMd5SecretConfigured(StringUtils.isNotBlank(entity.getMd5SecretEnc()));
        response.setCertConfigured(StringUtils.isNotBlank(entity.getCertPublicPath())
                && StringUtils.isNotBlank(entity.getCertPrivatePath())
                && StringUtils.isNotBlank(entity.getCertPassword()));
        configHolder.getLoadedConfig(entity.getChannelCode()).ifPresent(config -> {
            response.setMemoryConfigLoaded(true);
            response.setMemoryConfig(toMemoryConfig(config));
        });
        return response;
    }

    @Transactional
    public void create(ChannelConfigRequest req) {
        normalizeRequest(req);
        if (platformChannelConfigService.selectByChannelCode(req.getChannelCode()).isPresent()) {
            throw new PaymentException("DUPLICATE", "通道已存在: " + req.getChannelCode());
        }
        PlatformChannelConfigDO entity = toEntity(req, null);
        entity.setStatus(1);
        platformChannelConfigService.save(entity);
        configHolder.reload(req.getChannelCode());
    }

    @Transactional
    public void update(String channelCode, ChannelConfigRequest req) {
        normalizeRequest(req);
        PlatformChannelConfigDO existing = platformChannelConfigService.selectByChannelCode(channelCode)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "通道不存在: " + channelCode));
        PlatformChannelConfigDO entity = toEntity(req, existing);
        entity.setChannelCode(channelCode);
        platformChannelConfigService.updateByChannelCode(entity);
        configHolder.reload(channelCode);
    }

    @Transactional
    public void enable(String channelCode) {
        setStatus(channelCode, 1);
        configHolder.reload(channelCode);
    }

    @Transactional
    public void disable(String channelCode) {
        setStatus(channelCode, 0);
        configHolder.reload(channelCode);
    }

    public void reload(String channelCode) {
        platformChannelConfigService.selectByChannelCode(channelCode)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "通道不存在: " + channelCode));
        configHolder.reload(channelCode);
    }

    public String testConnection(String channelCode) {
        if (!channelRegistry.exists(channelCode)) {
            return "FAIL: 通道 Adapter 未注册（无对应实现类）";
        }
        try {
            return channelRegistry.get(channelCode).getAdapter().adapterType();
        } catch (Exception e) {
            return "FAIL: " + e.getMessage();
        }
    }

    private void setStatus(String channelCode, int status) {
        PlatformChannelConfigDO entity = platformChannelConfigService.selectByChannelCode(channelCode)
                .orElseThrow(() -> new PaymentException("NOT_FOUND", "通道不存在: " + channelCode));
        entity.setStatus(status);
        platformChannelConfigService.updateByChannelCode(entity);
    }

    private PlatformChannelConfigDO toEntity(ChannelConfigRequest request, PlatformChannelConfigDO existing) {
        normalizeModes(request);
        if (existing == null) {
            return channelConfigAdminMapper.toEntity(request);
        }
        channelConfigAdminMapper.updateEntity(request, existing);
        return existing;
    }

    private ChannelConfigResponse toResponse(PlatformChannelConfigDO entity) {
        ChannelConfigResponse response = channelConfigAdminMapper.toAdminResponse(entity);
        boolean adapterRegistered = channelRegistry.containsAdapterType(entity.getAdapterType());
        response.setAdapterRegistered(adapterRegistered);
        response.setAdapterStatusMessage(adapterRegistered ? "适配器已注册，可正常使用" : "适配器未加载或对应插件缺失，当前通道无法发起交易");
        return response;
    }

    private Map<String, Object> toMemoryConfig(PlatformChannelConfig config) {
        Map<String, Object> memoryConfig = new LinkedHashMap<>();
        memoryConfig.put("channelCode", config.getChannelCode());
        memoryConfig.put("channelName", config.getChannelName());
        memoryConfig.put("adapterType", config.getAdapterType());
        memoryConfig.put("apiUrl", config.getApiUrl());
        memoryConfig.put("bindCallbackUrl", config.getBindCallbackUrl());
        memoryConfig.put("payCallbackUrl", config.getPayCallbackUrl());
        memoryConfig.put("payoutCallbackUrl", config.getPayoutCallbackUrl());
        memoryConfig.put("refundCallbackUrl", config.getRefundCallbackUrl());
        memoryConfig.put("signScheme", config.getSignScheme() == null ? null : config.getSignScheme().name());
        memoryConfig.put("enabled", config.getEnabled());
        memoryConfig.put("supportBind", config.getSupportBind());
        memoryConfig.put("supportPay", config.getSupportPay());
        memoryConfig.put("supportPayout", config.getSupportPayout());
        memoryConfig.put("supportRefund", config.getSupportRefund());
        memoryConfig.put("supportUnbind", config.getSupportUnbind());
        memoryConfig.put("supportCancel", config.getSupportCancel());
        memoryConfig.put("callbackTimeoutSec", config.getCallbackTimeoutSec());
        memoryConfig.put("bindModes", enumNames(config.getBindModes()));
        memoryConfig.put("payModes", enumNames(config.getPayModes()));
        memoryConfig.put("payoutModes", enumNames(config.getPayoutModes()));
        memoryConfig.put("refundModes", enumNames(config.getRefundModes()));
        memoryConfig.put("resultModes", enumNames(config.getResultModes()));
        memoryConfig.put("merchantId", config.getMerchantId());
        memoryConfig.put("appId", config.getAppId());
        memoryConfig.put("secretKey", config.getSecretKey());
        memoryConfig.put("publicKey", config.getPublicKey());
        memoryConfig.put("privateKeyConfigured", StringUtils.isNotBlank(config.getPrivateKey()));
        memoryConfig.put("md5SecretConfigured", StringUtils.isNotBlank(config.getMd5Secret()));
        memoryConfig.put("certPrivatePath", config.getCertPrivatePath());
        memoryConfig.put("certPublicPath", config.getCertPublicPath());
        memoryConfig.put("certPasswordConfigured", StringUtils.isNotBlank(config.getCertPassword()));
        memoryConfig.put("extraConfig", config.getExtraConfig());
        memoryConfig.put("extra", config.getExtra() == null ? Collections.emptyMap() : config.getExtra());
        return memoryConfig;
    }

    private List<String> enumNames(Set<? extends Enum<?>> values) {
        if (values == null || values.isEmpty()) {
            return Collections.emptyList();
        }
        return values.stream().map(Enum::name).collect(Collectors.toList());
    }

    private void normalizeModes(ChannelConfigRequest request) {
        if (!request.isSupportBind()) {
            request.setBindModes(null);
        }
        if (!request.isSupportPay()) {
            request.setPayModes(null);
        }
        if (!request.isSupportPayout()) {
            request.setPayoutModes(null);
        }
        if (!request.isSupportRefund()) {
            request.setRefundModes(null);
        }
    }

    private void normalizeRequest(ChannelConfigRequest request) {
        request.setBindCallbackUrl(normalizeCallbackUrl(request.getBindCallbackUrl()));
        request.setPayCallbackUrl(normalizeCallbackUrl(request.getPayCallbackUrl()));
        request.setPayoutCallbackUrl(normalizeCallbackUrl(request.getPayoutCallbackUrl()));
        request.setRefundCallbackUrl(normalizeCallbackUrl(request.getRefundCallbackUrl()));
    }

    private String normalizeCallbackUrl(String callbackUrl) {
        if (StringUtils.isBlank(callbackUrl)) {
            return null;
        }
        return callbackUrl.endsWith("/") ? callbackUrl : callbackUrl + "/";
    }
}
