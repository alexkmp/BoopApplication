package com.boop.keycloak.admin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties(prefix = "keycloak.admin.pool")
public record KeycloakAdminPoolProperties(
        @DefaultValue("32") int maxTotal,
        @DefaultValue("32") int maxPerRoute,
        @DefaultValue("3s") Duration checkoutTimeout
) {
}
