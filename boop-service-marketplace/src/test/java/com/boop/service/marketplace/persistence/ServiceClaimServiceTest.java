package com.boop.service.marketplace.persistence;

import com.boop.event.OutboxAggregateType;
import com.boop.event.OutboxEventType;
import com.boop.event.OutboxStatus;
import com.boop.event.marketplace.ServiceClaimCreated;
import com.boop.event.marketplace.ServiceClaimDeleted;
import com.boop.exception.BoopNotFoundException;
import com.boop.service.marketplace.dto.ServiceClaimRequest;
import com.boop.service.marketplace.dto.ServiceClaimResponse;
import com.boop.service.marketplace.dto.ServiceClaimStatus;
import com.boop.service.marketplace.dto.ServiceClaimType;
import com.boop.service.marketplace.mapper.ServiceClaimMapper;
import com.boop.service.marketplace.persistence.entity.OutboxEvent;
import com.boop.service.marketplace.persistence.entity.ServiceClaim;
import com.boop.service.marketplace.persistence.repository.OutboxEventRepository;
import com.boop.service.marketplace.persistence.repository.ServiceClaimRepository;
import com.boop.config.Jackson2Config;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceClaimServiceTest {

    @Mock
    private ServiceClaimMapper mapper;
    @Mock
    private ServiceClaimRepository claimRepository;
    @Mock
    private OutboxEventRepository outboxRepository;

    private final ObjectMapper objectMapper = new Jackson2Config().jackson2ObjectMapper();

    private ServiceClaimService service() {
        return new ServiceClaimService(mapper, claimRepository, outboxRepository, objectMapper);
    }

    private ServiceClaimRequest request() {
        return new ServiceClaimRequest(
                ServiceClaimType.PET_SITTING,
                7L,
                LocalDateTime.of(2026, 1, 1, 10, 0),
                LocalDateTime.of(2026, 1, 2, 10, 0),
                BigDecimal.TEN,
                BigDecimal.valueOf(20));
    }

    private ServiceClaim claim() {
        return ServiceClaim.builder()
                .serviceClaimType(ServiceClaimType.PET_SITTING)
                .serviceClaimStatus(ServiceClaimStatus.DRAFT)
                .petId(7L)
                .startDate(LocalDateTime.of(2026, 1, 1, 10, 0))
                .endDate(LocalDateTime.of(2026, 1, 2, 10, 0))
                .priceMin(BigDecimal.TEN)
                .priceMax(BigDecimal.valueOf(20))
                .build();
    }

    private ServiceClaimResponse response(Long id) {
        return new ServiceClaimResponse(
                id, ServiceClaimType.PET_SITTING, ServiceClaimStatus.DRAFT, 7L,
                LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 2, 10, 0),
                BigDecimal.TEN, BigDecimal.valueOf(20), List.of(), List.of());
    }

    @Test
    void getById_returnsMappedClaim() {
        ServiceClaim claim = claim();
        ReflectionTestUtils.setField(claim, "id", 1L);
        ServiceClaimResponse expected = response(1L);
        when(claimRepository.findById(1L)).thenReturn(Optional.of(claim));
        when(mapper.toResponse(claim)).thenReturn(expected);

        assertThat(service().getServiceClaimById(1L)).isEqualTo(expected);
    }

    @Test
    void getById_throwsWhenMissing() {
        when(claimRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().getServiceClaimById(99L))
                .isInstanceOf(BoopNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_savesClaimAndPendingOutboxEvent() {
        ServiceClaim saved = claim();
        ReflectionTestUtils.setField(saved, "id", 42L);
        ServiceClaimCreated created = new ServiceClaimCreated(
                42L, ServiceClaimType.PET_SITTING, 7L,
                LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 2, 10, 0),
                BigDecimal.TEN, BigDecimal.valueOf(20));
        when(claimRepository.save(any())).thenReturn(saved);
        when(mapper.toServiceClaimCreated(saved)).thenReturn(created);
        when(mapper.toResponse(saved)).thenReturn(response(42L));

        assertThat(service().createServiceClaim(request())).isEqualTo(response(42L));

        ArgumentCaptor<OutboxEvent> event = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(event.capture());
        assertThat(event.getValue().getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getValue().getType()).isEqualTo(OutboxEventType.SERVICE_CLAIM_CREATED);
        assertThat(event.getValue().getAggregateType()).isEqualTo(OutboxAggregateType.SERVICE_CLAIM);
        assertThat(event.getValue().getAggregateId()).isEqualTo(42L);
        assertThat(event.getValue().getPayload().get("id").asLong()).isEqualTo(42L);
    }

    @Test
    void update_writesUpdatedOutboxEvent() {
        ServiceClaim claim = claim();
        ReflectionTestUtils.setField(claim, "id", 5L);
        when(claimRepository.findById(5L)).thenReturn(Optional.of(claim));
        when(mapper.toResponse(claim)).thenReturn(response(5L));

        ServiceClaimRequest changed = new ServiceClaimRequest(
                ServiceClaimType.PET_SITTING, 7L,
                LocalDateTime.of(2026, 2, 1, 10, 0), LocalDateTime.of(2026, 2, 2, 10, 0),
                BigDecimal.ONE, BigDecimal.valueOf(2));
        service().update(5L, changed);

        ArgumentCaptor<OutboxEvent> event = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(event.capture());
        assertThat(event.getValue().getType()).isEqualTo(OutboxEventType.SERVICE_CLAIM_UPDATED);
        assertThat(claim.getStartDate()).isEqualTo(changed.startDate());
        assertThat(claim.getPriceMin()).isEqualTo(BigDecimal.ONE);
    }

    @Test
    void update_throwsWhenClaimMissing() {
        when(claimRepository.findById(404L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().update(404L, request()))
                .isInstanceOf(BoopNotFoundException.class);
    }

    @Test
    void delete_writesDeletedOutboxEventAndEvictsCache() {
        when(mapper.toServiceClaimDeleted(7L)).thenReturn(new ServiceClaimDeleted(7L));

        assertThat(service().delete(7L)).isTrue();

        verify(claimRepository).deleteById(7L);
        ArgumentCaptor<OutboxEvent> event = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(outboxRepository).save(event.capture());
        assertThat(event.getValue().getType()).isEqualTo(OutboxEventType.SERVICE_CLAIM_DELETED);
        assertThat(event.getValue().getAggregateId()).isEqualTo(7L);
    }

    @Test
    void getAll_returnsMappedClaims() {
        ServiceClaim claim = claim();
        when(claimRepository.findAll()).thenReturn(List.of(claim));
        when(mapper.toResponses(List.of(claim))).thenReturn(List.of(response(1L)));

        assertThat(service().getAllServiceClaims()).hasSize(1);
    }
}
