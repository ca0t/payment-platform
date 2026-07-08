package com.pay.service.process;

import com.pay.domain.enums.type.OpType;
import lombok.Builder;
import lombok.Value;

/**
 * 状态机处理结果模型。
 *
 * <p>用于在状态机处理器和副作用执行器之间传递编排信息，避免副作用层再次回查订单状态。
 */
@Value
@Builder
public class PlatformProcessResult {
	/**
	 * 业务状态是否发生变化
	 */
	boolean stateChanged;
	/**
	 * 是否需要注册补偿任务
	 */
	boolean registerCompensation;
	/**
	 * 是否需要继续推进绑卡批次
	 */
	boolean advanceBindGroup;
	/**
	 * 关联业务单号
	 */
	String  bizNo;
	/**
	 * 操作类型
	 */
	OpType  opType;
	/**
	 * 关联业务账单号
	 */
	String  bizBillNo;
	/**
	 * 对账单累计金额的增量，支付为正、退款为负
	 */
	Long    amountDelta;

	/**
	 * 构造“忽略处理”的结果。
	 *
	 * @param bizNo 业务单号
	 * @param opType 操作类型
	 * @return 不触发副作用的空结果
	 */
	public static PlatformProcessResult ignored(String bizNo, OpType opType) {
		return PlatformProcessResult.builder()
				.bizNo(bizNo)
				.opType(opType)
				.stateChanged(false)
				.registerCompensation(false)
				.advanceBindGroup(false)
				.build();
	}
}
