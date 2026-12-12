package com.boop.config;

import org.junit.jupiter.api.Test;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RedisConfigTest {

    private final BoopRedisProperties properties = new BoopRedisProperties();

    @Test
    void appliesPerCacheTtlFromProperties() {
        properties.setTtl(Map.of("owner.byId", 10, "owner.byLogin", 20));
        RedisCacheManager cacheManager = new RedisConfig(properties).redisCacheManager(template());

        Map<String, RedisCacheConfiguration> initialConfigurations = org.springframework.test.util.ReflectionTestUtils
                .invokeMethod(cacheManager, "getInitialCacheConfiguration");
        Duration ownerById = initialConfigurations.get("owner.byId")
                .getTtlFunction().getTimeToLive(null, null);

        assertThat(ownerById).isEqualTo(Duration.ofSeconds(10));
    }

    @Test
    void usesFiveMinuteDefaultForUnconfiguredCache() {
        properties.setTtl(Map.of());
        RedisCacheManager cacheManager = new RedisConfig(properties).redisCacheManager(template());

        RedisCacheConfiguration defaultConfiguration = org.springframework.test.util.ReflectionTestUtils
                .invokeMethod(cacheManager, "getDefaultCacheConfiguration");
        Duration defaultTtl = defaultConfiguration.getTtlFunction().getTimeToLive(null, null);

        assertThat(defaultTtl).isEqualTo(Duration.ofMinutes(5));
    }

    @Test
    void configuresStringKeysAndJsonValues() {
        RedisTemplate<String, Object> template = new RedisConfig(properties).redisTemplate(mock(RedisConnectionFactory.class));

        assertThat(template.getKeySerializer()).isInstanceOf(StringRedisSerializer.class);
        assertThat(template.getValueSerializer()).isNotNull();
    }

    private RedisTemplate<String, Object> template() {
        RedisConnectionFactory factory = mock(RedisConnectionFactory.class);
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);
        template.setValueSerializer(RedisSerializer.json());
        template.afterPropertiesSet();
        return template;
    }
}
