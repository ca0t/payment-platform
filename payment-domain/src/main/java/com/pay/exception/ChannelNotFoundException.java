package com.pay.exception;

public class ChannelNotFoundException extends PaymentException {
    public ChannelNotFoundException(String message) {
        super("CHANNEL_NOT_FOUND", message);
    }
}
