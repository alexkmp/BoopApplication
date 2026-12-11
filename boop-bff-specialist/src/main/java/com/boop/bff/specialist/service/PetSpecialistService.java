package com.boop.bff.specialist.service;

import com.boop.admin.dto.KeycloakUserInfo;
import com.boop.admin.dto.KeycloakUserRole;
import com.boop.bff.specialist.dto.PetSpecialistInfoResponse;
import com.boop.bff.specialist.integration.PetSpecialistServiceIntegration;
import com.boop.jwt.JwtUtils;
import com.boop.specialists.dto.PetSpecialistDataFullResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PetSpecialistService {

    private Logger log = LoggerFactory.getLogger(PetSpecialistService.class);

    private final PetSpecialistServiceIntegration petSpecialistServiceIntegration;
    private final JwtUtils jwtUtils;
    private final ExecutorService bffCallExecutor;

    public PetSpecialistInfoResponse getLoggedSpecialistInfo(Authentication auth) {
        String login = jwtUtils.getPrincipalNameFromAuth(auth);
        String token = jwtUtils.getToken(auth);
        try {
            Future<PetSpecialistDataFullResponse> specialistDataFuture =
                    bffCallExecutor.submit(() -> petSpecialistServiceIntegration.getPetSpecialist(login, token));
            Future<KeycloakUserInfo> keycloakDataFuture =
                    bffCallExecutor.submit(() -> petSpecialistServiceIntegration.getPetSpecialistKeycloakData(login));
            try {
                PetSpecialistDataFullResponse specialistDataResponse = specialistDataFuture.get();
                KeycloakUserInfo specialistKeycloakData = keycloakDataFuture.get();
                return createPetSpecialistInfoResponse(specialistDataResponse, specialistKeycloakData);
            } catch (ExecutionException ex) {
                log.warn("getPetSpecialist failed: {}", ex.getCause().toString());
                throw asRuntimeException(ex.getCause());
            } finally {
                specialistDataFuture.cancel(true);
                keycloakDataFuture.cancel(true);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting for outgoing calls", ex);
        }
    }

    private RuntimeException asRuntimeException(Throwable cause) {
        if (cause instanceof RuntimeException runtimeException) {
            return runtimeException;
        }
        return new IllegalStateException(cause);
    }

    private PetSpecialistInfoResponse createPetSpecialistInfoResponse(PetSpecialistDataFullResponse specialistDataResponse, KeycloakUserInfo ownerKeycloakData) {
        return new PetSpecialistInfoResponse(
                specialistDataResponse.id(), specialistDataResponse.login(), specialistDataResponse.phone(), specialistDataResponse.email(),
                specialistDataResponse.firstName(), specialistDataResponse.lastName(), specialistDataResponse.about(),
                ownerKeycloakData.roles().stream().map(KeycloakUserRole::name).collect(Collectors.toUnmodifiableList())
        );
    }
}
