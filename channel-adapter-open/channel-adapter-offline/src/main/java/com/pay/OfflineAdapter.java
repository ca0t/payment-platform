package com.pay;


import com.pay.adapter.PaymentChannelAdapter;
import com.pay.channel.*;
import com.pay.oplog.PlatformOpLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * OfflineAdapater
 *
 * @author wangyi.
 * @date 2026/4/25 11:49
 */

@Slf4j
@Component
@RequiredArgsConstructor
public class OfflineAdapter implements PaymentChannelAdapter {

	private final PlatformOpLogService platformOpLogService;

	@Override
	public String adapterType() {
		return "OFFLINE";
	}

	@Override
	public String adapterName() {
		return "线下履约";
	}

	@Override
	public ChannelResult initiatePay(PayRequest req) {
		platformOpLogService.logChannelRequest(req.getLogId(), req);
		try {
			TimeUnit.SECONDS.sleep(5);
		}catch (InterruptedException e){
			log.error("", e);
		}
		return ChannelResult.success(adapterType(), req.getPayNo(), req.getPayNo(), "", "SUCCESS");
	}

	@Override
	public ChannelResult queryPay(PayRequest req) {
		platformOpLogService.logChannelRequest(req.getLogId(), req);
		try {
			TimeUnit.SECONDS.sleep(5);
		}catch (InterruptedException e){
			log.error("", e);
		}
		return ChannelResult.success(adapterType(), req.getPayNo(), req.getPayNo(), "", "SUCCESS");
	}

	@Override
	public ChannelResult initiatePayout(PayoutRequest req) {
		platformOpLogService.logChannelRequest(req.getLogId(), req);
		try {
			TimeUnit.SECONDS.sleep(3);
		}catch (InterruptedException e){
			log.error("", e);
		}
		return ChannelResult.success(adapterType(), req.getPayoutNo(), req.getPayoutNo(), "", "SUCCESS");
	}

	@Override
	public ChannelResult queryPayout(PayoutRequest req) {
		platformOpLogService.logChannelRequest(req.getLogId(), req);
		try {
			TimeUnit.SECONDS.sleep(3);
		}catch (InterruptedException e){
			log.error("", e);
		}
		return ChannelResult.success(adapterType(), req.getPayoutNo(), req.getPayoutNo(), "", "SUCCESS");
	}

	@Override
	public ChannelResult initiateRefund(RefundRequest req) {
		platformOpLogService.logChannelRequest(req.getLogId(), req);
		try {
			TimeUnit.SECONDS.sleep(3);
		}catch (InterruptedException e){
			log.error("", e);
		}
		return ChannelResult.success(adapterType(), req.getRefundNo(), req.getRefundNo(), "", "SUCCESS");
	}

	@Override
	public ChannelResult queryRefund(RefundRequest req) {
		platformOpLogService.logChannelRequest(req.getLogId(), req);
		try {
			TimeUnit.SECONDS.sleep(3);
		}catch (InterruptedException e){
			log.error("", e);
		}
		return ChannelResult.success(adapterType(), req.getRefundNo(), req.getRefundNo(), "", "SUCCESS");
	}
}
