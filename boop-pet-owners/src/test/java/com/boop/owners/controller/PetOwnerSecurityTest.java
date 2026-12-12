package com.boop.owners.controller;

import com.boop.jwt.converter.ServletJwtConverter;
import com.boop.owners.config.SecurityConfig;
import com.boop.owners.persistence.PetOwnerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PetOwnerController.class)
@ContextConfiguration(classes = {PetOwnerController.class, SecurityConfig.class, ServletJwtConverter.class, PetOwnerSecurityTest.JwtTestConfig.class})
class PetOwnerSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PetOwnerService petOwnerService;

    @TestConfiguration
    static class JwtTestConfig {
        @Bean
        JwtDecoder jwtDecoder() {
            return token -> Jwt.withTokenValue(token)
                    .header("alg", "none")
                    .claim("sub", "test-user")
                    .build();
        }
    }

    @Test
    void protectedEndpointWithoutTokenReturns401() throws Exception {
        mvc.perform(get("/api/pet-owners"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void actuatorPathIsNotBlockedBySecurity() throws Exception {
        // No actuator slice here: 404 means security allowed the request through.
        mvc.perform(get("/owners-actuator/health"))
                .andExpect(status().isNotFound());
    }
}
