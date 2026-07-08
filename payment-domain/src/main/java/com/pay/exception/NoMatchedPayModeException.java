package com.pay.exception;

public class NoMatchedPayModeException extends PaymentException {
    public NoMatchedPayModeException(String channelCode) {
        super("NO_MATCHED_PAY_MODE", "No suitable pay mode found for channel: " + channelCode);
    }
}
