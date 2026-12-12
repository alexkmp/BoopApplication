package com.boop.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class Jackson2ConfigTest {

    private final ObjectMapper mapper = new Jackson2Config().jackson2ObjectMapper();

    @Test
    void serializesJavaTimeAsIsoString() throws Exception {
        String json = mapper.writeValueAsString(Map.of("at", LocalDateTime.of(2026, 12, 12, 15, 30)));

        assertThat(json).contains("\"2026-12-12T15:30:00\"");
    }

    @Test
    void writesDatesAsTimestampsDisabled() {
        assertThat(mapper.isEnabled(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)).isFalse();
    }
}
