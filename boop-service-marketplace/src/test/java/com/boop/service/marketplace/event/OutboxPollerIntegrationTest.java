package com.boop.service.marketplace.event;

import com.boop.config.Jackson2Config;
import com.boop.event.OutboxAggregateType;
import com.boop.event.OutboxEventType;
import com.boop.event.OutboxStatus;
import com.boop.event.marketplace.ServiceClaimCreated;
import com.boop.service.marketplace.dto.ServiceClaimType;
import com.boop.service.marketplace.persistence.entity.OutboxEvent;
import com.boop.service.marketplace.persistence.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Tag("integration")
@ActiveProfiles("test")
@EmbeddedKafka(partitions = 1, topics = {"service-marketplace-topic"})
@Testcontainers
class OutboxPollerIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private OutboxEventRepository repository;
    @Autowired
    private OutboxPoller poller;
    @Autowired
    private EmbeddedKafkaBroker broker;

    private final ObjectMapper objectMapper = new Jackson2Config().jackson2ObjectMapper();

    @Test
    void poll_publishesPendingEventAndMarksItSent() {
        OutboxEvent event = repository.save(OutboxEvent.builder()
                .aggregateId(42L)
                .aggregateType(OutboxAggregateType.SERVICE_CLAIM)
                .status(OutboxStatus.PENDING)
                .type(OutboxEventType.SERVICE_CLAIM_CREATED)
                .payload(objectMapper.valueToTree(new ServiceClaimCreated(
                        42L, ServiceClaimType.PET_SITTING, 7L,
                        LocalDateTime.of(2026, 1, 1, 10, 0),
                        LocalDateTime.of(2026, 1, 2, 10, 0),
                        BigDecimal.TEN, BigDecimal.valueOf(20))))
                .attempts(0)
                .build());

        poller.poll();

        assertThat(repository.findById(event.getId()).orElseThrow().getStatus())
                .isEqualTo(OutboxStatus.SENT);

        Map<String, Object> props = KafkaTestUtils.consumerProps(broker, "outbox-it", false);
        props.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<>(
                props, new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            consumer.subscribe(List.of("service-marketplace-topic"));
            ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(10));

            assertThat(records.count()).isPositive();
            ConsumerRecord<String, String> record = records.iterator().next();
            assertThat(record.key()).isEqualTo("service-claim-42");
            assertThat(record.value()).contains("\"id\":42");
        }
    }
}
