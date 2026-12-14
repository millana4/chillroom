package chillroom.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.interceptor.CacheErrorHandler;

@Slf4j
@RequiredArgsConstructor
public class RedisCacheErrorHandler implements CacheErrorHandler {
    private final RedisMetrics redisMetrics;

    @Override
    public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
        log.warn("Read cache error: cache={}, key={}, reason={}",
                cache.getName(), key, exception.getMessage());
        redisMetrics.error("cache", "get");
    }

    @Override
    public void handleCachePutError(RuntimeException exception, Cache cache, Object key, Object value) {
        log.warn("Write cache error: cache={}, key={}, reason={}",
                cache.getName(), key, exception.getMessage());
        redisMetrics.error("cache", "put");
    }

    @Override
    public void handleCacheEvictError(RuntimeException exception, Cache cache, Object key) {
        log.warn("Evict cache error: cache={}, key={}, reason={}",
                cache.getName(), key, exception.getMessage());
        redisMetrics.error("cache", "evict");
    }

    @Override
    public void handleCacheClearError(RuntimeException exception, Cache cache) {
        log.warn("Clear cache error: cache={}, key={}, reason={}",
                cache.getName(), exception.getMessage());
        redisMetrics.error("cache", "clear");
    }
}
