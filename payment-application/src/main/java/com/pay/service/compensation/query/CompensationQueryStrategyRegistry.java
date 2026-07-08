package com.pay.service.compensation.query;

import com.pay.domain.enums.type.OpType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class CompensationQueryStrategyRegistry {

	private final Map<OpType, CompensationQueryStrategy> strategies = new EnumMap<>(OpType.class);

	public CompensationQueryStrategyRegistry(List<CompensationQueryStrategy> strategyList) {
		for (CompensationQueryStrategy strategy : strategyList) {
			CompensationQueryStrategy previous = strategies.put(strategy.opType(), strategy);
			if (previous != null) {
				throw new IllegalStateException("Duplicate compensation query strategy for opType: " + strategy.opType());
			}
		}
	}

	public CompensationQueryStrategy get(OpType opType) {
		CompensationQueryStrategy strategy = strategies.get(opType);
		if (strategy == null) {
			throw new IllegalArgumentException("Unsupported opType: " + opType);
		}
		return strategy;
	}
}
