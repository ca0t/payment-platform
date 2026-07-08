package com.pay.config;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
@RequiredArgsConstructor
public class PaymentAdminAccessFilter extends OncePerRequestFilter {

    private final PaymentProperties paymentProperties;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String requestPath = request.getRequestURI().substring(request.getContextPath().length());
        String configuredPrefix = PaymentAdminWebConfig.normalizePathPrefix(paymentProperties.getAdmin().getPathPrefix());
        boolean adminEnabled = paymentProperties.getAdmin().isEnabled();

        if (requestPath.startsWith("/pay-admin") && (!adminEnabled || !"/pay-admin".equals(configuredPrefix))) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        if (requestPath.startsWith(configuredPrefix) && !adminEnabled) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        filterChain.doFilter(request, response);
    }
}
