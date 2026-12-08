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

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PetSpecialistService {

    private Logger log = LoggerFactory.getLogger(PetSpecialistService.class);

    private final PetSpecialistServiceIntegration petSpecialistServiceIntegration;
    private final JwtUtils jwtUtils;

    public PetSpecialistInfoResponse getLoggedSpecialistInfo(Authentication auth) {
        String login = jwtUtils.getPrincipalNameFromAuth(auth);
        String token = jwtUtils.getToken(auth);
        try {
            PetSpecialistDataFullResponse specialistDataResponse = petSpecialistServiceIntegration.getPetSpecialist(login, token);
            KeycloakUserInfo specialistKeycloakData = petSpecialistServiceIntegration.getPetSpecialistKeycloakData(login);
            return createPetSpecialistInfoResponse(specialistDataResponse, specialistKeycloakData);
        } catch (Exception ex) {
            log.warn("getPetSpecialist failed: {}", ex.toString());
            throw ex;
        }
    }

    private PetSpecialistInfoResponse createPetSpecialistInfoResponse(PetSpecialistDataFullResponse specialistDataResponse, KeycloakUserInfo ownerKeycloakData) {
        return new PetSpecialistInfoResponse(
                specialistDataResponse.id(), specialistDataResponse.login(), specialistDataResponse.phone(), specialistDataResponse.email(),
                specialistDataResponse.firstName(), specialistDataResponse.lastName(), specialistDataResponse.about(),
                ownerKeycloakData.roles().stream().map(KeycloakUserRole::name).collect(Collectors.toUnmodifiableList())
        );
    }
}
