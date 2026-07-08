package com.pay.open.admin.convert;

import com.pay.admin.dto.request.ChannelConfigRequest;
import com.pay.open.admin.dto.response.ChannelConfigResponse;
import com.pay.domain.entity.PlatformChannelConfigDO;
import org.mapstruct.AfterMapping;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Mapper(componentModel = "spring")
public interface ChannelConfigAdminMapper {

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	@Mapping(target = "status", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	@Mapping(target = "privateKeyEnc", ignore = true)
	@Mapping(target = "md5SecretEnc", ignore = true)
	PlatformChannelConfigDO toEntity(ChannelConfigRequest request);

	@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
	@Mapping(target = "status", ignore = true)
	@Mapping(target = "updatedAt", ignore = true)
	@Mapping(target = "privateKeyEnc", ignore = true)
	@Mapping(target = "md5SecretEnc", ignore = true)
	void updateEntity(ChannelConfigRequest request, @MappingTarget PlatformChannelConfigDO entity);

	@Mapping(target = "enabled", expression = "java(response.getStatus() == 1)")
	@Mapping(target = "privateKeyConfigured", ignore = true)
	@Mapping(target = "md5SecretConfigured", ignore = true)
	@Mapping(target = "certConfigured", ignore = true)
	@Mapping(target = "adapterRegistered", ignore = true)
	@Mapping(target = "adapterStatusMessage", ignore = true)
	@Mapping(target = "memoryConfig", ignore = true)
	@Mapping(target = "memoryConfigLoaded", ignore = true)
	@Mapping(target = "supportedPayModes", ignore = true)
	@Mapping(target = "supportedBindModes", ignore = true)
	@Mapping(target = "supportedPayoutModes", ignore = true)
	@Mapping(target = "supportedRefundModes", ignore = true)
	@Mapping(target = "privateKey", ignore = true)
	@Mapping(target = "md5Secret", ignore = true)
	ChannelConfigResponse toAdminResponse(PlatformChannelConfigDO response);

	List<ChannelConfigResponse> toAdminResponseListFromEntity(List<PlatformChannelConfigDO> responseList);

	@AfterMapping
	default void fillSensitiveFields(ChannelConfigRequest request, @MappingTarget PlatformChannelConfigDO entity) {
		if (request.getPrivateKey() != null && !request.getPrivateKey().trim().isEmpty()) {
			entity.setPrivateKeyEnc(request.getPrivateKey());
		}
		if (request.getMd5Secret() != null && !request.getMd5Secret().trim().isEmpty()) {
			entity.setMd5SecretEnc(request.getMd5Secret());
		}
		if (request.getExtraConfig() == null || request.getExtraConfig().trim().isEmpty()) {
			entity.setExtraConfig("{}");
		}
	}

	@AfterMapping
	default void fillSupportedModes(PlatformChannelConfigDO entity, @MappingTarget ChannelConfigResponse response) {
		response.setSupportedBindModes(parseEnums(entity.getBindModes(), com.pay.domain.enums.mode.BindMode.class));
		response.setSupportedPayModes(parseEnums(entity.getPayModes(), com.pay.domain.enums.mode.PayMode.class));
		response.setSupportedPayoutModes(parseEnums(entity.getPayoutModes(), com.pay.domain.enums.mode.PayoutMode.class));
		response.setSupportedRefundModes(parseEnums(entity.getRefundModes(), com.pay.domain.enums.mode.RefundMode.class));
	}

	default <E extends Enum<E>> List<E> parseEnums(String value, Class<E> enumClass) {
		if (value == null || value.trim().isEmpty()) {
			return Collections.emptyList();
		}
		return Arrays.stream(value.split(","))
				.map(String::trim)
				.filter(item -> !item.isEmpty())
				.map(item -> Enum.valueOf(enumClass, item))
				.collect(java.util.stream.Collectors.toList());
	}
}
