package com.boop.specialists.controller;

import com.boop.exception.BoopNotFoundException;
import com.boop.specialists.api.PetSpecialistOperations;
import com.boop.specialists.dto.PetSpecialistRequest;
import com.boop.specialists.dto.PetSpecialistDataFullResponse;
import com.boop.specialists.persistence.PetSpecialistService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class PetSpecialistController implements PetSpecialistOperations {

    private final PetSpecialistService petSpecialistService;

    @Override
    @PreAuthorize("hasAnyRole('SPECIALIST')")
    public List<PetSpecialistDataFullResponse> getAll() {
        return petSpecialistService.getAllPetSpecialists();
    }

    @Override
    @PreAuthorize("hasAnyRole('SPECIALIST')")
    public PetSpecialistDataFullResponse getById(Long id) throws BoopNotFoundException {
        return petSpecialistService.getById(id);
    }

    @Override
    @PreAuthorize("hasAnyRole('SPECIALIST')")
    public PetSpecialistDataFullResponse findByLogin(String login) {
        return petSpecialistService.findByLogin(login);
    }

    @Override
    public PetSpecialistDataFullResponse create(PetSpecialistRequest petSpecialistRequest) {
        return petSpecialistService.create(petSpecialistRequest);
    }

    @Override
    @PreAuthorize("hasAnyRole('SPECIALIST')")
    public PetSpecialistDataFullResponse update(Long id, PetSpecialistRequest petSpecialistRequest) throws BoopNotFoundException {
        return petSpecialistService.update(id, petSpecialistRequest);
    }

    @Override
    @PreAuthorize("hasAnyRole('SPECIALIST')")
    public Boolean delete(Long id) {
        return petSpecialistService.delete(id);
    }
}
