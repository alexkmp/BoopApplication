package com.boop.keycloak.admin.config;

import org.jboss.resteasy.client.jaxrs.ResteasyClient;
import org.jboss.resteasy.client.jaxrs.internal.ResteasyClientBuilderImpl;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.JacksonProvider;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class KeycloakAdminConfig {

    private final KeycloakAdminApiProperties keycloakAdminApiProperties;
    private final KeycloakAdminPoolProperties poolProperties;

    public KeycloakAdminConfig(KeycloakAdminApiProperties keycloakAdminApiProperties,
                               KeycloakAdminPoolProperties poolProperties) {
        this.keycloakAdminApiProperties = keycloakAdminApiProperties;
        this.poolProperties = poolProperties;
    }

    @Bean(destroyMethod = "close")
    public Keycloak keycloak() {
        ResteasyClient resteasyClient = new ResteasyClientBuilderImpl()
                .connectionPoolSize(poolProperties.maxTotal())
                .maxPooledPerRoute(poolProperties.maxPerRoute())
                .connectionCheckoutTimeout(poolProperties.checkoutTimeout().toMillis(), TimeUnit.MILLISECONDS)
                .build();
        // A custom RESTEasy client bypasses Keycloak's default provider setup.
        resteasyClient.register(JacksonProvider.class, 100);

        return KeycloakBuilder.builder()
                .serverUrl(keycloakAdminApiProperties.endpoint())
                .realm(keycloakAdminApiProperties.realm())
                .grantType(OAuth2Constants.CLIENT_CREDENTIALS)
                .clientId(keycloakAdminApiProperties.adminClientId())
                .clientSecret(keycloakAdminApiProperties.adminClientSecret())
                .resteasyClient(resteasyClient)
                .build();
    }
}
