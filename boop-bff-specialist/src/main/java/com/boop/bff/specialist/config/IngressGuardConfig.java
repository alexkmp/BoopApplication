package com.boop.bff.specialist.config;

import com.boop.filter.IngressGuardFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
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
            MeterRegistry meterRegistry,
            @Qualifier("jackson2ObjectMapper") ObjectMapper objectMapper) {
        RateLimiter rateLimiter = rateLimiterRegistry.rateLimiter("bffIngress");
        Bulkhead bulkhead = bulkheadRegistry.bulkhead("bffIngress");
        Counter rateLimited = rejectionCounter(meterRegistry, "rate_limited");
        Counter bulkheadFull = rejectionCounter(meterRegistry, "bulkhead_full");
        IngressGuardFilter filter = new IngressGuardFilter(
                () -> {
                    boolean permitted = rateLimiter.acquirePermission();
                    if (!permitted) {
                        rateLimited.increment();
                    }
                    return permitted;
                },
                () -> {
                    boolean permitted = bulkhead.tryAcquirePermission();
                    if (!permitted) {
                        bulkheadFull.increment();
                    }
                    return permitted;
                },
                bulkhead::onComplete,
                objectMapper);
        FilterRegistrationBean<IngressGuardFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setName("ingressGuardFilter");
        return registration;
    }

    private Counter rejectionCounter(MeterRegistry meterRegistry, String reason) {
        return Counter.builder("boop.ingress.rejected")
                .tag("reason", reason)
                .register(meterRegistry);
    }
}
