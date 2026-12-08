package com.boop.owners.controller;

import com.boop.exception.BoopNotFoundException;
import com.boop.owners.api.PetOwnerOperations;
import com.boop.owners.dto.PetOwnerRequest;
import com.boop.owners.dto.PetOwnerDataFullResponse;
import com.boop.owners.event.PetOwnerEventProducer;
import com.boop.owners.persistence.PetOwnerService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PetOwnerController implements PetOwnerOperations {

    private final PetOwnerService petOwnerService;
    private final PetOwnerEventProducer petOwnerEventProducer;

    @Override
    @PreAuthorize("hasAnyRole('OWNER')")
    public List<PetOwnerDataFullResponse> getAll() {
        return petOwnerService.getAllPetOwners();
    }

    @Override
    @PreAuthorize("hasAnyRole('OWNER')")
    public PetOwnerDataFullResponse getById(Long id) throws BoopNotFoundException {
        return petOwnerService.getById(id);
    }

    @Override
    @PreAuthorize("hasAnyRole('OWNER')")
    public PetOwnerDataFullResponse findByLogin(String login) {
        PetOwnerDataFullResponse response = petOwnerService.findByLogin(login);
        petOwnerEventProducer.sendMessage("byLogin","owner-topic", response);
        return response;
    }

    @Override
    public PetOwnerDataFullResponse create(PetOwnerRequest petOwnerRequest) {
        return petOwnerService.create(petOwnerRequest);
    }

    @Override
    @PreAuthorize("hasAnyRole('OWNER')")
    public PetOwnerDataFullResponse update(Long id, PetOwnerRequest petOwnerRequest) throws BoopNotFoundException {
        return petOwnerService.update(id, petOwnerRequest);
    }

    @Override
    @PreAuthorize("hasAnyRole('OWNER')")
    public Boolean delete(Long id) {
        return petOwnerService.delete(id);
    }
}
