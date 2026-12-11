package com.boop.keycloak.admin.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakAdminPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(TestConfiguration.class);

    @Test
    void poolAndCacheUseDefaultsWhenPropertiesAreMissing() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            KeycloakAdminPoolProperties pool = context.getBean(KeycloakAdminPoolProperties.class);
            KeycloakAdminCacheProperties cache = context.getBean(KeycloakAdminCacheProperties.class);

            assertThat(pool.maxTotal()).isEqualTo(32);
            assertThat(pool.maxPerRoute()).isEqualTo(32);
            assertThat(pool.checkoutTimeout()).isEqualTo(Duration.ofSeconds(3));
            assertThat(cache.enabled()).isTrue();
            assertThat(cache.ttl()).isEqualTo(Duration.ofSeconds(45));
            assertThat(cache.maxSize()).isEqualTo(10_000);
        });
    }

    @Test
    void poolAndCacheReadOverrides() {
        runner.withPropertyValues(
                        "keycloak.admin.pool.max-total=8",
                        "keycloak.admin.pool.max-per-route=4",
                        "keycloak.admin.pool.checkout-timeout=2s",
                        "keycloak.admin.cache.enabled=false",
                        "keycloak.admin.cache.ttl=10s",
                        "keycloak.admin.cache.max-size=100")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    KeycloakAdminPoolProperties pool = context.getBean(KeycloakAdminPoolProperties.class);
                    KeycloakAdminCacheProperties cache = context.getBean(KeycloakAdminCacheProperties.class);

                    assertThat(pool.maxTotal()).isEqualTo(8);
                    assertThat(pool.maxPerRoute()).isEqualTo(4);
                    assertThat(pool.checkoutTimeout()).isEqualTo(Duration.ofSeconds(2));
                    assertThat(cache.enabled()).isFalse();
                    assertThat(cache.ttl()).isEqualTo(Duration.ofSeconds(10));
                    assertThat(cache.maxSize()).isEqualTo(100);
                });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties({KeycloakAdminPoolProperties.class, KeycloakAdminCacheProperties.class})
    static class TestConfiguration {
    }
}
