package com.boop.bff.owner.service;

import com.boop.admin.dto.KeycloakUserInfo;
import com.boop.admin.dto.KeycloakUserRole;
import com.boop.bff.owner.dto.PetOwnerInfoResponse;
import com.boop.bff.owner.integration.PetOwnerServiceIntegration;
import com.boop.jwt.JwtUtils;
import com.boop.owners.dto.PetOwnerDataFullResponse;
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
public class PetOwnerService {

    private Logger log = LoggerFactory.getLogger(PetOwnerService.class);

    private final PetOwnerServiceIntegration petOwnerServiceIntegration;
    private final JwtUtils jwtUtils;
    private final ExecutorService bffCallExecutor;

    public PetOwnerInfoResponse getLoggedOwnerInfo(Authentication auth) {
        String login = jwtUtils.getPrincipalNameFromAuth(auth);
        String token = jwtUtils.getToken(auth);
        try {
            Future<PetOwnerDataFullResponse> ownerDataFuture =
                    bffCallExecutor.submit(() -> petOwnerServiceIntegration.getPetOwner(login, token));
            Future<KeycloakUserInfo> keycloakDataFuture =
                    bffCallExecutor.submit(() -> petOwnerServiceIntegration.getPetOwnerKeycloakData(login));
            try {
                PetOwnerDataFullResponse ownerDataResponse = ownerDataFuture.get();
                KeycloakUserInfo ownerKeycloakData = keycloakDataFuture.get();
                return createPetOwnerInfoResponse(ownerDataResponse, ownerKeycloakData);
            } catch (ExecutionException ex) {
                log.warn("getPetOwner failed: {}", ex.getCause().toString());
                throw asRuntimeException(ex.getCause());
            } finally {
                ownerDataFuture.cancel(true);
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

    private PetOwnerInfoResponse createPetOwnerInfoResponse(PetOwnerDataFullResponse ownerDataResponse, KeycloakUserInfo ownerKeycloakData) {
        return new PetOwnerInfoResponse(
                ownerDataResponse.id(), ownerDataResponse.login(), ownerDataResponse.phone(), ownerDataResponse.email(),
                ownerDataResponse.firstName(), ownerDataResponse.lastName(), ownerDataResponse.about(),
                ownerKeycloakData.roles().stream().map(KeycloakUserRole::name).collect(Collectors.toUnmodifiableList())
        );
    }
}
