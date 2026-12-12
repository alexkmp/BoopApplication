package com.boop.jwt.converter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ServletJwtConverterTest {

    private final ServletJwtConverter converter = new ServletJwtConverter();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(converter, "principleAttribute", "preferred_username");
        ReflectionTestUtils.setField(converter, "resourceId", "boop-application-client");
    }

    @Test
    void convert_extractsClientRolesAndPrincipal() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("preferred_username", "owner1")
                .claim("resource_access", Map.of(
                        "boop-application-client", Map.of("roles", List.of("OWNER"))))
                .build();

        var authentication = converter.convert(jwt);

        assertThat(authentication.getName()).isEqualTo("owner1");
        assertThat(authentication.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_OWNER");
    }

    @Test
    void convert_withoutResourceAccess_returnsEmptyAuthorities() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("sub", "user-1")
                .build();

        var authentication = converter.convert(jwt);

        assertThat(authentication.getAuthorities()).isEmpty();
    }

    @Test
    void convert_withoutConfiguredPrincipalClaim_fallsBackToSubject() {
        ReflectionTestUtils.setField(converter, "principleAttribute", null);
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("sub", "user-1")
                .build();

        var authentication = converter.convert(jwt);

        assertThat(authentication.getName()).isEqualTo("user-1");
    }
}
