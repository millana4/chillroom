package chillroom.config;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.cache.Cache;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.Mockito.mock;

public class RedisCacheErrorHandlerTest {
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final RedisCacheErrorHandler handler = new RedisCacheErrorHandler(new RedisMetrics(registry));
    private final Cache cache = mock(Cache.class);
    private final RuntimeException error = new RuntimeException("Redis unavailable");
    private double errors(String operation) {
        return registry.get("redis.errors").tags("component", "cache", "operation", operation).counter().count();
    }

    @Test
    void getErrorIsSwallowedAndCounted() {
        assertThatCode(() -> handler.handleCacheGetError(error, cache, "key")).doesNotThrowAnyException();
        assertThat(errors("get")).isEqualTo(1);
    }

    @Test
    void putErrorIsSwallowedAndCounted() {
        assertThatCode(() -> handler.handleCachePutError(error, cache, "key", "value")).doesNotThrowAnyException();
        assertThat(errors("put")).isEqualTo(1);
    }

    @Test
    void evictErrorIsSwallowedAndCounted() {
        assertThatCode(() -> handler.handleCacheEvictError(error, cache, "key")).doesNotThrowAnyException();
        assertThat(errors("evict")).isEqualTo(1);
    }

    @Test
    void clearErrorIsSwallowedAndCounted() {
        assertThatCode(() -> handler.handleCacheClearError(error, cache)).doesNotThrowAnyException();
        assertThat(errors("clear")).isEqualTo(1);
    }
}