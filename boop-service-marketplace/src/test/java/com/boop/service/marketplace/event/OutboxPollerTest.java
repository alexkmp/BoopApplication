package com.boop.service.marketplace.event;

import com.boop.event.OutboxAggregateType;
import com.boop.event.OutboxEventType;
import com.boop.event.OutboxStatus;
import com.boop.event.marketplace.ServiceClaimCreated;
import com.boop.service.marketplace.persistence.entity.OutboxEvent;
import com.boop.service.marketplace.persistence.repository.OutboxEventRepository;
import com.boop.config.Jackson2Config;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OutboxPollerTest {

    @Mock
    private OutboxEventRepository repository;
    @Mock
    private KafkaTemplate<String, Object> kafkaTemplate;

    private final ObjectMapper objectMapper = new Jackson2Config().jackson2ObjectMapper();

    private OutboxPoller poller() {
        return new OutboxPoller(repository, kafkaTemplate, objectMapper);
    }

    private OutboxEvent event(Long id, OutboxEventType type) {
        OutboxEvent event = OutboxEvent.builder()
                .aggregateId(42L)
                .aggregateType(OutboxAggregateType.SERVICE_CLAIM)
                .status(OutboxStatus.PENDING)
                .type(type)
                .payload(objectMapper.valueToTree(new ServiceClaimCreated(
                        42L, null, 7L,
                        LocalDateTime.of(2026, 1, 1, 10, 0), LocalDateTime.of(2026, 1, 2, 10, 0),
                        BigDecimal.TEN, BigDecimal.valueOf(20))))
                .attempts(0)
                .build();
        ReflectionTestUtils.setField(event, "id", id);
        return event;
    }

    @Test
    void poll_withNoPendingEventsDoesNothing() {
        when(repository.findTop100ByStatusOrderByCreationDateAsc(OutboxStatus.PENDING))
                .thenReturn(List.of());

        poller().poll();

        verify(kafkaTemplate, never()).send(anyString(), anyString(), any());
    }

    @Test
    void poll_sendsEventWithAggregateKeyAndMarksItSent() {
        OutboxEvent event = event(42L, OutboxEventType.SERVICE_CLAIM_CREATED);
        when(repository.findTop100ByStatusOrderByCreationDateAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(event));
        when(repository.findById(42L)).thenReturn(Optional.of(event));
        when(kafkaTemplate.send(eq("service-marketplace-topic"), eq("service-claim-42"), any()))
                .thenReturn(CompletableFuture.completedFuture(mock(SendResult.class)));

        poller().poll();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(event.getProcessionDate()).isNotNull();
        verify(repository).save(event);
    }

    @Test
    void poll_marksEventFailedWhenKafkaSendFails() {
        OutboxEvent event = event(42L, OutboxEventType.SERVICE_CLAIM_CREATED);
        when(repository.findTop100ByStatusOrderByCreationDateAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(event));
        when(repository.findById(42L)).thenReturn(Optional.of(event));
        CompletableFuture<SendResult<String, Object>> failed =
                CompletableFuture.failedFuture(new RuntimeException("broker down"));
        when(kafkaTemplate.send(eq("service-marketplace-topic"), eq("service-claim-42"), any()))
                .thenReturn(failed);

        poller().poll();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getAttempts()).isEqualTo(1);
        verify(repository).save(event);
    }

    @Test
    void poll_marksUnknownEventTypeFailedWithoutSending() {
        OutboxEvent event = event(42L, null);
        when(repository.findTop100ByStatusOrderByCreationDateAsc(OutboxStatus.PENDING))
                .thenReturn(List.of(event));
        when(repository.findById(42L)).thenReturn(Optional.of(event));

        poller().poll();

        assertThat(event.getAttempts()).isEqualTo(1);
        verify(kafkaTemplate, never()).send(anyString(), anyString(), any());
    }
}
