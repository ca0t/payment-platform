package com.pay.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pay.domain.entity.PlatformOpLogDO;
import com.pay.query.request.OpLogQueryCondition;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 支付操作全流水日志 Mapper。
 *
 * <pre>
 * 写操作约定：
 *   insert()           → BaseMapper 提供，记录第一阶段（业务入参）
 *   updateChannelReq() → 补充第二阶段（发往三方的参数）
 *   updateChannelResp()→ 补充第三阶段（三方响应 + 耗时 + 最终状态）
 *
 * 查操作主要用于排查和对账，不在核心链路上，按需扩展。
 * </pre>
 */
@Mapper
public interface PlatformOpLogMapper extends BaseMapper<PlatformOpLogDO> {

    // ── 写操作 ────────────────────────────────────────────────────────────

    /**
     * 补充发往三方的请求参数（第二阶段）。
     * 在调用 Adapter 之前调用，记录签名前明文（已脱敏）。
     */
    int updateChannelRequest(@Param("id")             long id,
                             @Param("channelRequest") String channelRequest);

    /**
     * 补充三方响应结果（第三阶段）。
     * 在 Adapter 调用返回后立即调用，记录原始响应、最终状态、耗时。
     */
    int updateChannelResponse(@Param("id")              long id,
                              @Param("channelResponse") String channelResponse,
                              @Param("resultStatus")    String resultStatus,
                              @Param("failCode")        String failCode,
                              @Param("failMsg")         String failMsg,
                              @Param("durationMs")      int durationMs);

    int updateBizResult(@Param("id") long id,
                        @Param("channelResponse") String channelResponse,
                        @Param("resultStatus") String resultStatus,
                        @Param("failCode") String failCode,
                        @Param("failMsg") String failMsg);

    // ── 查操作（排查/对账用）─────────────────────────────────────────────

    /**
     * 按业务单号查询该单所有操作日志，时间正序。
     * 用于在管理后台查看一笔业务的完整操作链路。
     */
    List<PlatformOpLogDO> selectByBizNo(@Param("bizNo") String bizNo);

    /**
     * 按通道 + 时间范围查询，用于对账。
     */
    List<PlatformOpLogDO> selectByChannelAndTimeRange(
            @Param("channelCode") String channelCode,
            @Param("startTime")   LocalDateTime startTime,
            @Param("endTime")     LocalDateTime endTime);

    /**
     * 按链路追踪 ID 查询，用于跨系统排查问题。
     */
    List<PlatformOpLogDO> selectByTraceId(@Param("traceId") String traceId);

    List<PlatformOpLogDO> selectByQuery(@Param("q") OpLogQueryCondition query);
}
