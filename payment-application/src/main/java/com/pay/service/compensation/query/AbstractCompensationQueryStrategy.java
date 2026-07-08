package com.pay.service.compensation.query;

import com.pay.channel.ChannelResult;
import com.pay.service.support.PlatformBaseService;

import java.util.function.Supplier;

abstract class AbstractCompensationQueryStrategy extends PlatformBaseService {

	protected ChannelResult executeQuery(Long logId, Supplier<ChannelResult> supplier) {
		if (logId == null) {
			return supplier.get();
		}
		return execute(logId, supplier);
	}
}
