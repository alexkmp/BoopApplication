package com.boop.service.marketplace.persistence.entity;

import com.boop.event.OutboxStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxEventTest {

    @Test
    void markSent_setsStatusAndProcessionDate() {
        OutboxEvent event = OutboxEvent.builder().status(OutboxStatus.PENDING).attempts(0).build();

        event.markSent();

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(event.getProcessionDate()).isNotNull();
    }

    @Test
    void markFailed_staysPendingUntilFifthFailureThenFails() {
        OutboxEvent event = OutboxEvent.builder().status(OutboxStatus.PENDING).attempts(0).build();

        for (int i = 1; i <= 4; i++) {
            event.markFailed();
            assertThat(event.getAttempts()).isEqualTo(i);
            assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        }

        event.markFailed();

        assertThat(event.getAttempts()).isEqualTo(5);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
    }
}
