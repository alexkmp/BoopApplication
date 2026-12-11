package com.boop.bff.specialist.config;

import com.boop.filter.IngressGuardFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IngressGuardConfig {

    @Bean
    public FilterRegistrationBean<IngressGuardFilter> ingressGuardFilter(
            RateLimiterRegistry rateLimiterRegistry,
            BulkheadRegistry bulkheadRegistry,
            @Qualifier("jackson2ObjectMapper") ObjectMapper objectMapper) {
        RateLimiter rateLimiter = rateLimiterRegistry.rateLimiter("bffIngress");
        Bulkhead bulkhead = bulkheadRegistry.bulkhead("bffIngress");
        IngressGuardFilter filter = new IngressGuardFilter(
                rateLimiter::acquirePermission,
                bulkhead::tryAcquirePermission,
                bulkhead::onComplete,
                objectMapper);
        FilterRegistrationBean<IngressGuardFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setName("ingressGuardFilter");
        return registration;
    }
}
