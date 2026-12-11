package com.boop.keycloak.admin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "keycloak.admin.cache")
public record KeycloakAdminCacheProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("45s") Duration ttl,
        @DefaultValue("10000") long maxSize
) {
}
