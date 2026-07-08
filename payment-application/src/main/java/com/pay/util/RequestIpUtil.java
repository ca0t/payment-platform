package com.pay.util;

import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.net.InetAddress;

public final class RequestIpUtil {

    private static final String LOOPBACK_IP = "127.0.0.1";

    private static final String[] IP_HEADER_NAMES = new String[]{
            "X-Forwarded-For",
            "X-Real-IP",
            "Proxy-Client-IP",
            "WL-Proxy-Client-IP"
    };

    private RequestIpUtil() {
    }

    public static String resolveClientIp(String clientIp) {
        String normalizedClientIp = trimToNull(clientIp);
        if (normalizedClientIp != null) {
            return normalizedClientIp;
        }
        HttpServletRequest request = currentRequest();
        if (request != null) {
            for (String headerName : IP_HEADER_NAMES) {
                String headerValue = extractForwardedIp(request.getHeader(headerName));
                if (headerValue != null) {
                    return headerValue;
                }
            }
            String remoteAddr = trimToNull(request.getRemoteAddr());
            if (remoteAddr != null) {
                return remoteAddr;
            }
        }
        return resolveLocalIp();
    }

    private static HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest();
        }
        return null;
    }

    private static String extractForwardedIp(String headerValue) {
        String normalizedHeaderValue = trimToNull(headerValue);
        if (normalizedHeaderValue == null) {
            return null;
        }
        String firstIp = normalizedHeaderValue.split(",")[0];
        String normalizedIp = trimToNull(firstIp);
        if (normalizedIp == null || "unknown".equalsIgnoreCase(normalizedIp)) {
            return null;
        }
        return normalizedIp;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static String resolveLocalIp() {
        try {
            String localIp = trimToNull(InetAddress.getLocalHost().getHostAddress());
            return localIp != null ? localIp : LOOPBACK_IP;
        } catch (Exception ex) {
            return LOOPBACK_IP;
        }
    }
}
