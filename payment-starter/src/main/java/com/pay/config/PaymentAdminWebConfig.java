package com.pay.config;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "payment.admin", name = "enabled", havingValue = "true")
public class PaymentAdminWebConfig implements WebMvcConfigurer {

    private final PaymentProperties paymentProperties;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String pathPrefix = normalizePathPrefix(paymentProperties.getAdmin().getPathPrefix());
        registry.addResourceHandler(pathPrefix + "/**")
                .addResourceLocations("classpath:/static/pay-admin/");
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        String pathPrefix = normalizePathPrefix(paymentProperties.getAdmin().getPathPrefix());
        registry.addRedirectViewController(pathPrefix, pathPrefix + "/");
        registry.addViewController(pathPrefix + "/").setViewName("forward:" + pathPrefix + "/index.html");
    }

    static String normalizePathPrefix(String pathPrefix) {
        if (pathPrefix == null || pathPrefix.trim().isEmpty()) {
            return "/payment-admin";
        }
        String normalized = pathPrefix.trim();
        if (!normalized.startsWith("/")) {
            normalized = "/" + normalized;
        }
        if (normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized;
    }
}
