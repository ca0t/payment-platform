package com.pay.open.command.bind.dto.response;

import com.pay.open.admin.dto.response.BindRouteConfigResponse;
import com.pay.channel.ChannelResult;
import com.pay.domain.enums.action.BindNextAction;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 绑卡操作响应，用于发起、确认、查询等操作后的统一返回。
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ApiBindOperationResponse {
    /**
     * 当前关联的绑卡订单号
     */
    private String bindOrderNo;
    /**
     * 绑卡组号
     */
    private String groupNo;
    /**
     * 当前挂起所在通道
     */
    private String currentChannelCode;
    /**
     * 当前结果状态
     */
    private ChannelResult.Status status;
    /**
     * 需要跳转时返回的地址
     */
    private String redirectUrl;
    /**
     * 前端下一步应执行的操作。
     * 前端应直接依赖此字段驱动 UI，枚举值：
     * POLL / INPUT_CODE / REDIRECT / OAUTH / SKIPPED / INITIATE_NEXT / INITIATE_RETRY / DONE
     */
    private BindNextAction nextAction;
    /**
     * 结果说明消息
     */
    private String message;
    /**
     * 当前组内位置，从 1 开始。
     */
    private Integer currentRouteIndex;
    /**
     * 已完成通道数
     */
    private Integer completedChannels;
    /**
     * 已成功通道数
     */
    private Integer successChannels;
    /**
     * 总通道数
     */
    private Integer totalChannels;
    /**
     * 路由通道列表，按顺序排列，前端必须按此顺序发起。
     * 每个元素包含通道编码和该通道对应的绑卡模式，
     * 前端可据此提前渲染 UI（如某通道是短信验证，提前准备输入框）。
     */
    private List<BindRouteConfigResponse> bindRoutes;
    /**
     * 绑卡组银行卡信息。
     */
    private ApiBindBankCardInfoResponse bankCardInfo;
}
