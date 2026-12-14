package chillroom.config;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RedisMetrics {
    private final MeterRegistry meterRegistry;

    public void error(String component, String operation) {
        meterRegistry.counter("redis.errors", "component", component, "operation", operation).increment();
    }
}
