package com.boop.service.marketplace.controller;

import com.boop.exception.BoopNotFoundException;
import com.boop.service.marketplace.api.ServiceClaimOperations;
import com.boop.service.marketplace.dto.ServiceClaimRequest;
import com.boop.service.marketplace.dto.ServiceClaimResponse;
import com.boop.service.marketplace.persistence.ServiceClaimService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ServiceClaimController implements ServiceClaimOperations {

    private final ServiceClaimService serviceClaimService;

    @Override
    public List<ServiceClaimResponse> getAll() {
        return serviceClaimService.getAllServiceClaims();
    }

    @Override
    public ServiceClaimResponse getById(Long id) throws BoopNotFoundException {
        return serviceClaimService.getServiceClaimById(id);
    }

    @Override
    public ServiceClaimResponse create(ServiceClaimRequest serviceClaimRequest) {
        return serviceClaimService.createServiceClaim(serviceClaimRequest);
    }

    @Override
    public ServiceClaimResponse update(Long id, ServiceClaimRequest serviceClaimRequest) throws BoopNotFoundException {
        return serviceClaimService.update(id, serviceClaimRequest);
    }

    @Override
    public Boolean delete(Long id) {
        return serviceClaimService.delete(id);
    }
}
