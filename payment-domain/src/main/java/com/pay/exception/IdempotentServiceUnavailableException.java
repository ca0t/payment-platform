package com.pay.exception;

public class IdempotentServiceUnavailableException extends PaymentException {
	public IdempotentServiceUnavailableException(String key, Throwable cause) {
		super("IDEMPOTENT_SERVICE_UNAVAILABLE", "幂等服务暂不可用，拒绝处理请求: " + key, cause);
	}
}
