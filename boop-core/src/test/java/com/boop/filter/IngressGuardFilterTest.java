package com.boop.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IngressGuardFilterTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void rateLimitedRequest_returns429WithRetryAfter() throws Exception {
        IngressGuardFilter filter = filter(() -> false, () -> true, () -> { });
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("/api/bff/pet-owners"), response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("1");
        assertThat(response.getContentAsString()).contains("\"status\":429");
    }

    @Test
    void bulkheadFullRequest_returns503WithRetryAfter() throws Exception {
        IngressGuardFilter filter = filter(() -> true, () -> false, () -> { });
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request("/api/bff/pet-owners"), response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(503);
        assertThat(response.getHeader("Retry-After")).isEqualTo("1");
        assertThat(response.getContentAsString()).contains("\"status\":503");
    }

    @Test
    void permittedRequest_goesThroughAndReleasesBulkhead() throws Exception {
        AtomicBoolean released = new AtomicBoolean();
        IngressGuardFilter filter = filter(() -> true, () -> true, () -> released.set(true));
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request("/api/bff/pet-owners"), new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(released).isTrue();
    }

    @Test
    void bulkheadIsReleasedWhenDownstreamThrows() {
        AtomicBoolean released = new AtomicBoolean();
        IngressGuardFilter filter = filter(() -> true, () -> true, () -> released.set(true));
        FilterChain failingChain = (request, response) -> {
            throw new ServletException("downstream failed");
        };

        assertThatThrownBy(() -> filter.doFilter(request("/api/bff/pet-owners"),
                new MockHttpServletResponse(), failingChain))
                .isInstanceOf(ServletException.class);
        assertThat(released).isTrue();
    }

    @Test
    void nonApiPathsBypassTheGuard() throws Exception {
        AtomicBoolean called = new AtomicBoolean();
        IngressGuardFilter filter = filter(() -> {
            called.set(true);
            return false;
        }, () -> false, () -> { });
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request("/bff-owner-actuator/health"), new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
        assertThat(called).isFalse();
    }

    private IngressGuardFilter filter(java.util.function.BooleanSupplier rateLimiter,
                                      java.util.function.BooleanSupplier bulkhead,
                                      Runnable release) {
        return new IngressGuardFilter(rateLimiter, bulkhead, release, objectMapper);
    }

    private MockHttpServletRequest request(String path) {
        return new MockHttpServletRequest("GET", path);
    }
}
