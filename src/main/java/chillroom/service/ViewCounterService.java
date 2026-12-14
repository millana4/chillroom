package chillroom.service;

import chillroom.config.RedisMetrics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ViewCounterService {
    public static final String ARTICLE = "article";
    public static final String VIDEO = "video";
    public static final String PODCAST = "podcast";
    private  final StringRedisTemplate redisTemplate;
    private final RatingService ratingService;
    private final RedisMetrics redisMetrics;

    public long increment(String contentType, Long id) {
        try {
            Long views = redisTemplate.opsForValue().increment(key(contentType, id));
            ratingService.hit(contentType, id);
            return views == null ? 0 : views;
        } catch (DataAccessException e) {
            log.warn("Redis unavailable, view wasn't counted {}:{} ({})", contentType, id, e.getMessage());
            redisMetrics.error("counter", "increment");
            return 0;
        }
    }

    public long getViews(String contentType, Long id) {
        try {
            String value = redisTemplate.opsForValue().get(key(contentType, id));
            return value == null ? 0 : Long.parseLong(value);
        } catch (DataAccessException e) {
            log.warn("Redis unavailable, views weren't given {}:{} ({})", contentType, id, e.getMessage());
            redisMetrics.error("counter", "get");
            return 0;
        }
    }

    private String key(String contentType, Long id) {
        return "views:" + contentType + ":" + id;
    }
}
