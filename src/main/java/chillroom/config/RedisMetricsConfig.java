package chillroom.config;

import io.lettuce.core.metrics.MicrometerCommandLatencyRecorder;
import io.lettuce.core.metrics.MicrometerOptions;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.data.redis.autoconfigure.ClientResourcesBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedisMetricsConfig {

    @Bean
    public ClientResourcesBuilderCustomizer lettuceMetricsCustomizer(MeterRegistry meterRegistry) {
        return builder -> builder.commandLatencyRecorder(
                new MicrometerCommandLatencyRecorder(meterRegistry, MicrometerOptions.create()));
    }
}