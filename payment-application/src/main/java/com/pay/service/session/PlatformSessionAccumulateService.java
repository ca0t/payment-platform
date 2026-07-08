package com.pay.service.session;

import com.pay.domain.entity.PlatformBillPaymentSessionDO;
import com.pay.domain.enums.status.BillPaymentSessionStatus;
import com.pay.mapper.PlatformBillPaymentSessionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * 账单会话金额累计服务。
 *
 * <p>职责：
 * <ul>
 *   <li>按账单维度累计已付金额。</li>
 *   <li>在支付成功和退款回滚时同步推进账单会话状态。</li>
 *   <li>通过独立 Bean 配合 {@code @Retryable} 处理乐观锁冲突。</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PlatformSessionAccumulateService {

	private final PlatformBillPaymentSessionMapper sessionMapper;

	/**
	 * 按增量更新账单累计金额。
	 *
	 * @param bizBillNo 账单号
	 * @param delta 金额增量；支付成功传正数，退款回滚传负数
	 */
	@Transactional
	@Retryable(
			value = OptimisticLockException.class,
			maxAttempts = 3,
			backoff = @Backoff(delay = 50, multiplier = 2)
	)
	public void accumulate(String bizBillNo, long delta) {
		Optional<PlatformBillPaymentSessionDO> opt = sessionMapper.selectByBizBillNo(bizBillNo);
		// 账单会话不存在时直接跳过（如纯支付单模式，不依赖账单会话）
		if (!opt.isPresent()) {
			log.info("[platform] [Session] 账单会话不存在: {}", bizBillNo);
			return;
		}
		PlatformBillPaymentSessionDO session = opt.get();
		if (session == null) return;

		// 下界保护：退款不能让 paid_amount 变负（防止多次退款或并发退款累计超出实际已付金额）
		long newPaid = session.getPaidAmount() + delta;
		if (newPaid < 0) {
			log.info("[platform] [Session] 修正负的已付金额：billNo={}, old={}, new=0", bizBillNo, newPaid);
			delta = -session.getPaidAmount();
			newPaid = 0;
		}

		// 使用乐观锁版本号防止并发更新时数据漂移；version 不匹配时抛异常触发 @Retryable 重试
		int updated = sessionMapper.accumulatePaidAmount(bizBillNo, delta, session.getVersion());
		if (updated == 0) {
			// version 不匹配，触发重试
			throw new OptimisticLockException("账单会话版本冲突: " + bizBillNo);
		}

		// 更新 status：已付金额 >= 账单总额 → PAID（全额付清），否则保持 PARTIAL（部分已付）
		BillPaymentSessionStatus newStatus = newPaid >= session.getTotalAmount()
				? BillPaymentSessionStatus.PAID
				: BillPaymentSessionStatus.PARTIAL;
		sessionMapper.updateStatus(bizBillNo, newStatus);

		log.info("[platform] [Session] 账单累计更新: bizBillNo={} paidAmount={} status={}", bizBillNo, newPaid, newStatus);
	}


	/**
	 * 轻量级乐观锁异常。
	 */
	public static class OptimisticLockException extends RuntimeException {
		public OptimisticLockException(String msg) {
			super(msg);
		}
	}
}
