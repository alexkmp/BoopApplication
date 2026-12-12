package com.boop.jwt;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilsTest {

    private final JwtUtils jwtUtils = new JwtUtils();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(jwtUtils, "principleAttribute", "preferred_username");
    }

    @Test
    void getPrincipalNameFromAuth_readsConfiguredClaim() {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("preferred_username", "owner1")
                .claim("sub", "subject-1")
                .build();
        var auth = new JwtAuthenticationToken(jwt);

        assertThat(jwtUtils.getPrincipalNameFromAuth(auth)).isEqualTo("owner1");
    }

    @Test
    void getPrincipalNameFromAuth_fallsBackToSubjectWhenClaimNotConfigured() {
        ReflectionTestUtils.setField(jwtUtils, "principleAttribute", null);
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("sub", "subject-1")
                .build();
        var auth = new JwtAuthenticationToken(jwt);

        assertThat(jwtUtils.getPrincipalNameFromAuth(auth)).isEqualTo("subject-1");
    }

    @Test
    void getPrincipalNameFromAuth_rejectsNonJwtAuthentication() {
        var auth = new UsernamePasswordAuthenticationToken("user", "password", List.of());

        assertThatThrownBy(() -> jwtUtils.getPrincipalNameFromAuth(auth))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Cannot get principal name from auth");
    }

    @Test
    void getToken_returnsRawTokenValue() {
        Jwt jwt = Jwt.withTokenValue("raw-token")
                .header("alg", "none")
                .claim("sub", "user-1")
                .build();

        assertThat(jwtUtils.getToken(new JwtAuthenticationToken(jwt))).isEqualTo("raw-token");
    }

    @Test
    void getToken_rejectsNonJwtAuthentication() {
        var auth = new UsernamePasswordAuthenticationToken("user", "password", List.of());

        assertThatThrownBy(() -> jwtUtils.getToken(auth))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Cannot get token from auth");
    }
}
