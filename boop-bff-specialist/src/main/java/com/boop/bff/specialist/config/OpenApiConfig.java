package com.boop.bff.specialist.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    static final String SECURITY_SCHEME = "Bearer Authentication";

    @Bean
    OpenApiCustomizer oauth2SecurityScheme(
            @Value("${springdoc.oAuthFlow.authorizationUrl}") String authorizationUrl,
            @Value("${springdoc.oAuthFlow.tokenUrl}") String tokenUrl) {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            openApi.getComponents().addSecuritySchemes(SECURITY_SCHEME, new SecurityScheme()
                    .type(SecurityScheme.Type.OAUTH2)
                    .flows(new OAuthFlows().authorizationCode(new OAuthFlow()
                            .authorizationUrl(authorizationUrl)
                            .tokenUrl(tokenUrl)
                            .scopes(new Scopes()
                                    .addString("openid", "OpenID Connect")
                                    .addString("profile", "Profile")
                                    .addString("email", "Email")
                                    .addString("roles", "Client roles")))));
        };
    }
}
