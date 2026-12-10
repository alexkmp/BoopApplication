package com.boop.bff.specialist.integration;

import com.boop.admin.dto.KeycloakUserInfo;
import com.boop.exception.BoopException;
import com.boop.exception.BoopNotFoundException;
import com.boop.keycloak.KeycloakApiService;
import com.boop.specialists.dto.PetSpecialistDataFullResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
@RequiredArgsConstructor
public class PetSpecialistServiceIntegration {

    private final RestClient specialistClient;
    private final KeycloakApiService keycloakApiService;

    private Logger log = LoggerFactory.getLogger(PetSpecialistServiceIntegration.class);

    @CircuitBreaker(name = "specialists")
    public PetSpecialistDataFullResponse getPetSpecialist(String login, String token) {
        try {
            return specialistClient.get().uri(
                            uriBuilder -> uriBuilder
                                    .path("/api/pet-specialists/find")
                                    .queryParam("login", login)
                                    .build()
                    )
                    .headers((header) -> header.setBearerAuth(token))
                    .retrieve()
                    .body(PetSpecialistDataFullResponse.class);
        } catch (RestClientResponseException ex) {
            throw handleException(ex);
        }
    }

    @CircuitBreaker(name = "keycloakApi")
    public KeycloakUserInfo getPetSpecialistKeycloakData(String username) {
        return keycloakApiService.getUserInfoByUsername(username, true);
    }

    private RuntimeException handleException(RestClientResponseException ex) {
        switch (HttpStatus.resolve(ex.getStatusCode().value())) {

            case NOT_FOUND:
                return new BoopNotFoundException(getErrorMessage(ex));

            case UNPROCESSABLE_ENTITY:
                return new BoopException(getErrorMessage(ex));

            default:
                log.warn("Got an unexpected HTTP error: {}, will rethrow it", ex.getStatusCode());
                log.warn("Error body: {}", ex.getResponseBodyAsString());
                return ex;
        }
    }

    private String getErrorMessage(RestClientResponseException ex) {
        //            return mapper.readValue(ex.getResponseBodyAsString(), HttpErrorInfo.class).getMessage();
        return ex.getResponseBodyAsString();
    }
}
