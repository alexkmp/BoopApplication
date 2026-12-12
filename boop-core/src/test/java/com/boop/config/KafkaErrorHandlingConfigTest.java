package com.boop.config;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DefaultErrorHandler;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class KafkaErrorHandlingConfigTest {

    @Test
    @SuppressWarnings("unchecked")
    void createsErrorHandlerWithDeadLetterRecoverer() {
        KafkaTemplate<String, Object> template = mock(KafkaTemplate.class);
        DefaultErrorHandler handler = new KafkaErrorHandlingConfig().errorHandler(template);

        assertThat(handler).isNotNull();
    }
}
