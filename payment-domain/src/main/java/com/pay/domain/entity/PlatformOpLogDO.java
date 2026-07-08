package com.pay.domain.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.mode.OpLogSourceMode;
import com.pay.domain.enums.type.OpLogType;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * 支付操作全流水日志。
 *
 * <pre>
 * 每一次操作最多产生 2 条记录：
 *   1. 业务入参落库（logBizRequest），此时 channelRequest/channelResponse 为空
 *   2. 三方调用返回后 UPDATE 补充 channelRequest/channelResponse/durationMs/resultStatus
 *
 * 回调、补偿调度场景一次性 INSERT 完整记录（来源 CHANNEL / SCHEDULER）。
 * </pre>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("platform_op_log")
public class PlatformOpLogDO {

    /** 自增主键 */
    @TableId(type = IdType.AUTO)
    private Long id;

    // ── 业务关联 ──────────────────────────────────────────────────────────

    /**
     * 关联业务单号。
     * pay_no / bind_order_no / refund_no / payout_no，
     * 在调用三方前已生成，与业务表主键保持一致，方便 JOIN 查询。
     */
    private String bizNo;

    /**
     * 操作类型。
     * 绑卡：BIND_VERIFY      绑卡前银行卡支持验证（业务方入参 → 验证结果）
     *       BIND_INIT        发起绑卡（业务方入参 → 三方请求/响应）
     *       BIND_CONFIRM     确认绑卡-输入验证码（入参 → 三方请求/响应）
     *       BIND_QUERY       查询绑卡结果（补偿调度）
     *       BIND_UNBIND      解绑银行卡
     *       BIND_CALLBACK    三方绑卡回调（三方推送 → 处理结果）
     * 支付：PAY_INIT         发起支付
     *       PAY_CONFIRM      确认支付-输入验证码
     *       PAY_QUERY        查询支付结果（补偿调度）
     *       PAY_CALLBACK     三方支付回调
     * 退款：REFUND_INIT      发起退款
     *       REFUND_QUERY     查询退款结果
     *       REFUND_CALLBACK  三方退款回调
     * 代付：PAYOUT_INIT      发起代付
     *       PAYOUT_QUERY     查询代付结果
     *       PAYOUT_CALLBACK  三方代付回调
     * CHANNEL_RELOAD（管理后台热加载）
     */
    private OpLogType opType;

    /**
     * 通道标识，路由确定后填入。
     * 发起阶段路由前为 null，回调阶段从 URL 路径参数取。
     */
    private String channelCode;

    // ── 请求端 ────────────────────────────────────────────────────────────

    /**
     * 请求来源。
     * BUSINESS  = 业务方主动调用
     * CHANNEL   = 三方异步回调
     * SCHEDULER = 补偿调度主动查询
     * ADMIN     = 管理后台人工操作
     */
    private OpLogSourceMode reqSource;

    /**
     * 业务方原始入参（JSON，脱敏后）。
     * 记录 bizOrderNo、amount、userId、channelCode 等，
     * 敏感字段（卡号、手机号、验证码）必须脱敏后再存。
     */
    @TableField("biz_request")
    private String bizRequest;

    /**
     * 发往三方的请求参数（JSON，签名前明文，脱敏后）。
     * 不记录私钥/密钥本身，只记录实际发出的业务参数。
     */
    @TableField("channel_request")
    private String channelRequest;

    // ── 响应端 ────────────────────────────────────────────────────────────

    /**
     * 三方返回的原始响应（JSON 或 XML 原文）。
     * 回调场景记录三方推送的原始报文。
     * 主动查询/发起场景记录 HTTP 响应体原文。
     */
    @TableField("channel_response")
    private String channelResponse;

    /**
     * 处理结果状态。
     * SUCCESS / FAILED / PENDING / NEED_CONFIRM / REDIRECT
     * 对应 ChannelResult.Status 枚举。
     */
    private ChannelResult.Status resultStatus;

    /** 标准化失败码 */
    private String failCode;

    /** 失败描述 */
    private String failMsg;

    // ── 性能与定位 ────────────────────────────────────────────────────────

    /**
     * 三方接口耗时（毫秒）。
     * 回调和调度查询场景此字段为 null。
     */
    private Integer durationMs;

    /**
     * 链路追踪 ID（MDC/SkyWalking/OpenTelemetry traceId）。
     * 调用方在 MDC 中放入 traceId，此处直接读取。
     */
    private String traceId;

    /**
     * 操作人。
     * 管理后台人工热加载/修改配置时记录操作人账号，
     * 自动流程（业务调用/回调/调度）为 null。
     */
    private String operator;

    /**
     * 处理节点 IP。
     * 多节点部署时快速定位日志所在机器。
     */
    private String serverIp;

    // ── 时间 ─────────────────────────────────────────────────────────────

    /**
     * 毫秒级时间戳，用 LocalDateTime 存（精度 3 位小数）。
     * 对应 MySQL DATETIME(3)。
     */
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
