package com.pay.service.compensation.query;

import com.pay.adapter.ChannelRegistry;
import com.pay.channel.ChannelResult;
import com.pay.domain.entity.PlatformCompensationTaskDO;
import com.pay.domain.enums.type.OpType;
import com.pay.service.process.PlatformProcessResult;

/**
 * 补偿查询策略接口。
 *
 * <pre>
 * 职责边界：
 *   query()  —— 向渠道发起一次主动查询，返回标准 ChannelResult。
 *              内部负责：写请求操作日志、组装渠道 Request、调用 Adapter。
 *   settle() —— 将 ChannelResult 交给状态机处理，并执行副作用（通知、累计等）。
 *              调度器与 Admin 后台均通过此方法驱动状态流转，不再各自维护 switch-case。
 *
 * 新增 OpType 时只需新增一个实现类并声明为 Spring Bean，无需修改任何调用方。
 * </pre>
 */
public interface CompensationQueryStrategy {

    /** 本策略处理的操作类型，用于注册到策略注册表。 */
    OpType opType();

    /**
     * 向渠道发起主动查询。
     *
     * @param task 补偿任务，包含 bizNo、channelCode、channelTraceNo 等上下文
     * @param ac   渠道适配器与配置的组合包装
     * @return 渠道返回的标准结果
     */
    ChannelResult query(PlatformCompensationTaskDO task, ChannelRegistry.AdapterWithConfig ac);

    /**
     * 将查询结果推进状态机并执行副作用。
     *
     * @param bizNo  业务单号（payNo / bindOrderNo / refundNo / payoutNo）
     * @param result 渠道返回的标准结果
     * @return 状态机处理结果，调用方可按需使用（调度器通常忽略，Admin 可返回给前端）
     */
    PlatformProcessResult settle(String bizNo, ChannelResult result);
}
