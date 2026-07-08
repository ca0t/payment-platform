package com.pay.service.compensation.query;

import com.pay.adapter.ChannelRegistry;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class CompensationQueryContext {
	PlatformCompensationTaskDO task;
	ChannelRegistry.AdapterWithConfig adapterWithConfig;
	Long logId;
}
