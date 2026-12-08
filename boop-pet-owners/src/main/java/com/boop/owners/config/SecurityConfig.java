package com.boop.owners.config;

import com.boop.jwt.converter.ServletJwtConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private ServletJwtConverter jwtConverter;

    public SecurityConfig(ServletJwtConverter jwtConverter) {
        this.jwtConverter = jwtConverter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(exchanges ->
                exchanges.requestMatchers(
                                "/headerrouting/**",
                                "/owners-actuator/**",
                                "/error/**",
                                "/owners/openapi/**",
                                "/owners/webjars/**",
                                "/api/admin/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/pet-owners").permitAll()
//                        .requestMatchers(HttpMethod.GET, "/api/pet-owners/find").permitAll()
                        .anyRequest().authenticated()
                )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter)))
            .build();
    }
}
