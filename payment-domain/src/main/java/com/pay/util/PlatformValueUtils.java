package com.pay.util;

import com.pay.exception.PaymentException;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

/**
 * 文本与简单值处理工具类。
 */
public final class PlatformValueUtils {

    private PlatformValueUtils() {
    }

    public static String maskBankCardNo(String bankCardNo) {
        String value = bankCardNo == null ? null : bankCardNo.trim();
        if (value != null && value.isEmpty()) {
            value = null;
        }
        if (value == null || value.length() <= 8) {
            return value;
        }
        return value.substring(0, 4) + "****" + value.substring(value.length() - 4);
    }

    public static String required(String value, String message) {
        String trimmed = StringUtils.trimToNull(value);
        if (trimmed == null) {
            throw new PaymentException("INVALID_PARAM", message);
        }
        return trimmed;
    }

    public static String requiredText(String value, String message) {
        return required(value, message);
    }

    public static Long requiredLong(Long value, String message) {
        if (value == null) {
            throw new PaymentException("INVALID_PARAM", message);
        }
        return value;
    }

    public static <T> T requiredObject(T value, String message) {
        if (value == null) {
            throw new PaymentException("INVALID_PARAM", message);
        }
        return value;
    }

    public static String trimToNull(String value) {
        return StringUtils.trimToNull(value);
    }

    public static String defaultIfBlank(String value, String defaultValue) {
        return StringUtils.defaultIfBlank(value, defaultValue);
    }

    public static boolean isBlank(String value) {
        return StringUtils.isBlank(value);
    }

    public static boolean isNotEmpty(Object value) {
        return ObjectUtils.isNotEmpty(value);
    }
}
