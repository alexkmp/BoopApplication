package com.boop.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class KafkaTopicConfigTest {

    private final BoopKafkaProperties properties = new BoopKafkaProperties();

    @Test
    void createsCompactedTopicWithConfiguredPartitionsAndReplicas() {
        NewTopic topic = ReflectionTestUtils.invokeMethod(
                new KafkaTopicConfig(properties),
                "toNewTopic",
                new BoopTopicConfig("owner-topic", 3, 3));

        assertThat(topic.name()).isEqualTo("owner-topic");
        assertThat(topic.numPartitions()).isEqualTo(3);
        assertThat(topic.replicationFactor()).isEqualTo((short) 3);
        assertThat(topic.configs()).containsEntry("cleanup.policy", "compact");
    }

    @Test
    void buildsAdminWithConfiguredBootstrapServers() {
        properties.setBootstrapServers("kafka1:9092,kafka2:9092");
        properties.setTopicConfigs(Map.of("owner", new BoopTopicConfig("owner-topic", 3, 3)));

        var admin = new KafkaTopicConfig(properties).admin();

        assertThat(admin.getConfigurationProperties())
                .containsEntry("bootstrap.servers", "kafka1:9092,kafka2:9092");
    }
}
