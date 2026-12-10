package com.boop.bff.owner.integration;

import com.boop.admin.dto.KeycloakUserInfo;
import com.boop.exception.BoopException;
import com.boop.exception.BoopNotFoundException;
import com.boop.keycloak.KeycloakApiService;
import com.boop.owners.dto.PetOwnerDataFullResponse;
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
public class PetOwnerServiceIntegration {

    private final RestClient ownerClient;
    private final KeycloakApiService keycloakApiService;

    private Logger log = LoggerFactory.getLogger(PetOwnerServiceIntegration.class);

    @CircuitBreaker(name = "owners")
    public PetOwnerDataFullResponse getPetOwner(String login, String token) {
        try {
            return ownerClient.get().uri(
                            uriBuilder -> uriBuilder
                                    .path("/api/pet-owners/find")
                                    .queryParam("login", login)
                                    .build()
                    )
                    .headers((header) -> header.setBearerAuth(token))
                    .retrieve()
                    .body(PetOwnerDataFullResponse.class);
        } catch (RestClientResponseException ex) {
            throw handleException(ex);
        }
    }

    @CircuitBreaker(name = "keycloakApi")
    public KeycloakUserInfo getPetOwnerKeycloakData(String username) {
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
