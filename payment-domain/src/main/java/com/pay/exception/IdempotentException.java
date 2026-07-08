package com.pay.exception;

public class IdempotentException extends PaymentException {
    public IdempotentException(String key) {
        super("IDEMPOTENT_DUPLICATE", "Duplicate request detected for key: " + key);
    }
}
