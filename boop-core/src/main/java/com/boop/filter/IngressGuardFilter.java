package com.boop.filter;

import com.boop.exception.HttpErrorInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.function.BooleanSupplier;

/**
 * Ingress guard shared by the BFF services. Rate limiting and bulkhead
 * semantics are supplied by callers, so this class stays free of
 * resilience4j dependencies and can be reused by any servlet service.
 */
public class IngressGuardFilter extends OncePerRequestFilter {

    private static final String RETRY_AFTER_SECONDS = "1";

    private final BooleanSupplier rateLimiterAcquire;
    private final BooleanSupplier bulkheadTryAcquire;
    private final Runnable bulkheadRelease;
    private final ObjectMapper objectMapper;

    public IngressGuardFilter(BooleanSupplier rateLimiterAcquire,
                              BooleanSupplier bulkheadTryAcquire,
                              Runnable bulkheadRelease,
                              ObjectMapper objectMapper) {
        this.rateLimiterAcquire = rateLimiterAcquire;
        this.bulkheadTryAcquire = bulkheadTryAcquire;
        this.bulkheadRelease = bulkheadRelease;
        this.objectMapper = objectMapper;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!rateLimiterAcquire.getAsBoolean()) {
            writeError(response, HttpStatus.TOO_MANY_REQUESTS, "Too many requests");
            return;
        }
        if (!bulkheadTryAcquire.getAsBoolean()) {
            writeError(response, HttpStatus.SERVICE_UNAVAILABLE, "Service is temporarily overloaded");
            return;
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            bulkheadRelease.run();
        }
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setHeader("Retry-After", RETRY_AFTER_SECONDS);
        response.setContentType("application/json");
        objectMapper.writeValue(response.getWriter(), new HttpErrorInfo(status, message));
    }
}
