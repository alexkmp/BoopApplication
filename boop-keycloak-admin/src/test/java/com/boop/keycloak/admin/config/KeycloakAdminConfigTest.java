package com.boop.keycloak.admin.config;

import org.junit.jupiter.api.Test;
import org.keycloak.admin.client.Keycloak;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class KeycloakAdminConfigTest {

    @Test
    void createsKeycloakClientWithCustomRestEasyPool() {
        KeycloakAdminApiProperties apiProperties = new KeycloakAdminApiProperties(
                "boop-app-realm",
                "client-uuid",
                "http://localhost:8080",
                "admin-client",
                "admin-secret");
        KeycloakAdminPoolProperties poolProperties = new KeycloakAdminPoolProperties(
                4, 4, Duration.ofSeconds(1));

        try (Keycloak keycloak = new KeycloakAdminConfig(apiProperties, poolProperties).keycloak()) {
            assertThat(keycloak).isNotNull();
        }
    }
}
