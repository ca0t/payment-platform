package com.pay.idempotent;

import com.pay.domain.entity.PlatformIdempotentRecordDO;
import com.pay.exception.IdempotentServiceUnavailableException;
import com.pay.mapper.PlatformIdempotentRecordMapper;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;

/**
 * 幂等服务 —— 基于 Redis SETNX + DB 持久化的幂等保障。
 *
 * <pre>
 * 使用场景：
 * 1）直接使用（@Service 自动装配）：
 *    - Spring 注入 RedissonClient 与 Mapper；
 *    - 过期时间 redisTtlHours 可通过 application.yml 配置；
 *
 * 2）SDK/Starter 构造：
 *    - 自动配置类调用三参构造传入属性值，不依赖 @Value；
 *
 * 设计：
 * - Redis 层用 SETNX 控制并发入口，TTL 防止长时间占用；
 * - 数据库层用于持久化幂等标记；
 * - 关键写操作使用独立事务，外层回滚不影响幂等标记；
 * - Redis 异常时对 tryMark 采用 fail-closed，避免并发降级误判。
 * </pre>
 */
@Slf4j
@Service
public class PlatformIdempotentService {

	private final RedissonClient                    redissonClient;
	private final PlatformIdempotentRecordMapper    idempotentMapper;
	private final long                              redisTtlHours;

	private static final String KEY_PREFIX = "idempotent:";


	/**
	 * 构造函数（支持外部传入 TTL 配置），便于自动配置类统一装配。
	 *
	 * @param redissonClient   Redis 客户端
	 * @param idempotentMapper 幂等记录 Mapper
	 * @param redisTtlHours    Redis 过期时间（小时）
	 */
	public PlatformIdempotentService(RedissonClient redissonClient,
	                                 PlatformIdempotentRecordMapper idempotentMapper,
	                                 @Value("${payment.idempotent.redis-ttl-hours:168}") long redisTtlHours) {
		this.redissonClient = redissonClient;
		this.idempotentMapper = idempotentMapper;
		this.redisTtlHours = redisTtlHours;
	}

	/**
	 * 幂等检查：判断指定幂等键是否已被占用/处理。
	 *
	 * @param idempotentKey 幂等键（建议由业务关键字段拼接）
	 * @return true=重复（已占用/已处理）；false=首次（可继续处理）
	 */
	public boolean exists(String idempotentKey) {
		String redisKey = KEY_PREFIX + idempotentKey;
		try {
			RBucket<String> bucket = redissonClient.getBucket(redisKey);
			// setIfAbsent：key 不存在时写入并返回 true（首次），已存在时返回 false（重复）
			boolean isNew = bucket.setIfAbsent("1", Duration.ofHours(redisTtlHours));
			if (isNew) {
				return false;   // 首次，不重复
			}
			log.info("[platform] [Idempotent] 检测到重复请求: {}", idempotentKey);
			return true;        // 重复
		} catch (Exception e) {
			// Redisson 不可用，降级到 DB 检查
			log.error("[platform] [Idempotent] Redisson 不可用，降级到数据库检查: {}", idempotentKey, e);
			return idempotentMapper.existsByIdempotentKey(idempotentKey);
		}
	}

	/**
	 * 原子占用幂等键并立即持久化。
	 *
	 * <p>返回 true 表示当前请求成功占用该 key，可以继续执行业务；返回 false 表示重复请求。
	 * Redis 使用 SETNX 抢占并发入口，数据库使用 INSERT IGNORE 做兜底，避免拆分 exists + mark
	 * 两步造成并发窗口。</p>
	 *
	 * @param idempotentKey 幂等键
	 * @param bizNo         业务单号/跟踪号
	 * @return true=占用成功，false=重复
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public boolean tryMark(String idempotentKey, String bizNo) {
		String redisKey = KEY_PREFIX + idempotentKey;
		boolean redisMarked = false;
		try {
			RBucket<String> bucket = redissonClient.getBucket(redisKey);
			redisMarked = bucket.setIfAbsent("1", Duration.ofHours(redisTtlHours));
			if (!redisMarked) {
				log.info("[platform] [Idempotent] 检测到重复请求: {}", idempotentKey);
				return false;
			}
		} catch (Exception e) {
			log.error("[platform] [Idempotent] Redisson 不可用，拒绝占用幂等键: {}", idempotentKey, e);
			throw new IdempotentServiceUnavailableException(idempotentKey, e);
		}

		try {
			int inserted = insertRecord(idempotentKey, bizNo);
			if (inserted > 0) {
				return true;
			}
			log.info("[platform] [Idempotent] 数据库检测到重复请求: {}", idempotentKey);
			return false;
		} catch (RuntimeException e) {
			if (redisMarked) {
				clearRedis(idempotentKey);
			}
			throw e;
		}
	}

	/**
	 * 持久化幂等记录到 DB（独立事务）。
	 * - 外层业务回滚不影响幂等标记，防止重放攻击；
	 * - 使用 INSERT IGNORE，重复插入静默忽略。
	 *
	 * @param idempotentKey 幂等键
	 * @param bizNo         业务单号/跟踪号
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void mark(String idempotentKey, String bizNo) {
		insertRecord(idempotentKey, bizNo);
	}

	private int insertRecord(String idempotentKey, String bizNo) {
		PlatformIdempotentRecordDO record = new PlatformIdempotentRecordDO();
		record.setIdempotentKey(idempotentKey);
		record.setBizNo(bizNo);
		return idempotentMapper.insertIgnore(record);
	}

	/**
	 * 清除幂等标记（仅在明确允许重试时使用）。
	 *
	 * 示例：支付失败且允许用户重试时，释放占位。
	 *
	 * @param idempotentKey 幂等键
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void clear(String idempotentKey) {
		clearRedis(idempotentKey);
		try {
			idempotentMapper.deleteById(idempotentKey);
		} catch (Exception e) {
			log.info("[Idempotent] 清除数据库幂等标记失败: {}", idempotentKey, e);
		}
	}

	private void clearRedis(String idempotentKey) {
		try {
			redissonClient.getBucket(KEY_PREFIX + idempotentKey).delete();
		} catch (Exception e) {
			log.info("[Idempotent] 清除 Redis 幂等标记失败: {}", idempotentKey, e);
		}
	}

	// ──────────────────────────────────────────────────────────────────────
	// 扩展：防并发重复提交（表单防抖 / 接口幂等锁）
	// 如果需要"同一用户同一操作在短时间内只能发起一次"，可使用 RLock：
	//
	// public boolean tryLock(String lockKey, long waitSeconds, long leaseSeconds) {
	//     RLock lock = redissonClient.getLock("lock:" + lockKey);
	//     try {
	//         return lock.tryLock(waitSeconds, leaseSeconds, TimeUnit.SECONDS);
	//     } catch (InterruptedException e) {
	//         Thread.currentThread().interrupt();
	//         return false;
	//     }
	// }
	//
	// public void unlock(String lockKey) {
	//     RLock lock = redissonClient.getLock("lock:" + lockKey);
	//     if (lock.isHeldByCurrentThread()) lock.unlock();
	// }
	// ──────────────────────────────────────────────────────────────────────
}
