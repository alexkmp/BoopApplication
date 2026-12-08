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

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PetOwnerService {

    private Logger log = LoggerFactory.getLogger(PetOwnerService.class);

    private final PetOwnerServiceIntegration petOwnerServiceIntegration;
    private final JwtUtils jwtUtils;

    public PetOwnerInfoResponse getLoggedOwnerInfo(Authentication auth) {
        String login = jwtUtils.getPrincipalNameFromAuth(auth);
        String token = jwtUtils.getToken(auth);
        try {
            PetOwnerDataFullResponse ownerDataResponse = petOwnerServiceIntegration.getPetOwner(login, token);
            KeycloakUserInfo ownerKeycloakData = petOwnerServiceIntegration.getPetOwnerKeycloakData(login);
            return createPetOwnerInfoResponse(ownerDataResponse, ownerKeycloakData);
        } catch (Exception ex) {
            log.warn("getPetOwner failed: {}", ex.toString());
            throw ex;
        }
    }

    private PetOwnerInfoResponse createPetOwnerInfoResponse(PetOwnerDataFullResponse ownerDataResponse, KeycloakUserInfo ownerKeycloakData) {
        return new PetOwnerInfoResponse(
                ownerDataResponse.id(), ownerDataResponse.login(), ownerDataResponse.phone(), ownerDataResponse.email(),
                ownerDataResponse.firstName(), ownerDataResponse.lastName(), ownerDataResponse.about(),
                ownerKeycloakData.roles().stream().map(KeycloakUserRole::name).collect(Collectors.toUnmodifiableList())
        );
    }
}
