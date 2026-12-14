package chillroom.config;

import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
public class CacheErrorConfig implements CachingConfigurer {
    private final RedisMetrics redisMetrics;

    @Override
    public CacheErrorHandler errorHandler() {
        return new RedisCacheErrorHandler(redisMetrics);
    }
}
