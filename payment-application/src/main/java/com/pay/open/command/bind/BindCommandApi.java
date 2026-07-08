package com.pay.open.command.bind;

import com.pay.open.command.bind.dto.response.ApiBindOperationResponse;
import com.pay.open.command.bind.dto.response.ApiUnbindCardResponse;
import com.pay.open.command.bind.dto.request.*;

/**
 * 绑卡命令型接口。
 */
public interface BindCommandApi {

    ApiBindOperationResponse createBindGroup(ApiCreateBindGroupRequest request);

    ApiBindOperationResponse initiateBind(ApiInitiateBindRequest request);

    ApiBindOperationResponse confirmBind(ApiConfirmBindRequest request);

    ApiBindOperationResponse queryBind(ApiQueryBindRequest request);

    /**
     * 查询绑卡组当前进度，用于前端恢复当前组内位置和下一步动作。
     */
    ApiBindOperationResponse queryBindGroup(ApiQueryBindGroupRequest request);

    ApiUnbindCardResponse unbindCard(ApiUnbindCardRequest request);

    /**
     * 处理绑卡通道回调，并返回通道要求的应答内容。
     */
    String handleCallback(String channelCode, String rawBody);
}
