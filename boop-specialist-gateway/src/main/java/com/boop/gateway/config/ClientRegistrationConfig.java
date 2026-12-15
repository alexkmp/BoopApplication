package com.boop.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;

import java.util.Map;

@Configuration
public class ClientRegistrationConfig {

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(
            @Value("${keycloak.public-url}") String publicUrl,
            @Value("${keycloak.host}") String internalHost,
            @Value("${keycloak.realm}") String realm,
            @Value("${KEYCLOAK_OAUTH_CLIENT_ID}") String clientId,
            @Value("${KEYCLOAK_OAUTH_CLIENT_SECRET}") String clientSecret) {
        String internalBase = "http://" + internalHost + ":8080/realms/" + realm;
        String publicBase = publicUrl + "/realms/" + realm;

        ClientRegistration registration = ClientRegistration.withRegistrationId("keycloak")
                .clientId(clientId)
                .clientSecret(clientSecret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/{action}/oauth2/code/{registrationId}")
                .scope("openid", "email", "profile", "roles")
                .authorizationUri(publicBase + "/protocol/openid-connect/auth")
                .tokenUri(internalBase + "/protocol/openid-connect/token")
                .jwkSetUri(internalBase + "/protocol/openid-connect/certs")
                .userInfoUri(internalBase + "/protocol/openid-connect/userinfo")
                .userNameAttributeName("preferred_username")
                .issuerUri(publicBase)
                .providerConfigurationMetadata(Map.of(
                        "end_session_endpoint", publicBase + "/protocol/openid-connect/logout"))
                .build();
        return new InMemoryClientRegistrationRepository(registration);
    }
}
