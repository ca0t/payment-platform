package com.pay.open.api.convert;

import com.pay.open.api.dto.response.PDeductRuleConfigApiResponse;
import com.pay.domain.entity.PlatformDeductRuleConfigDO;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface PDeductRuleConfigApiMapper {
	PDeductRuleConfigApiResponse toPDeductRuleConfigApiResponse(PlatformDeductRuleConfigDO platformDeductRuleConfigDO);

	List<PDeductRuleConfigApiResponse> toPDeductRuleConfigApiResponseList(List<PlatformDeductRuleConfigDO> platformDeductRuleConfigDOList);
}
