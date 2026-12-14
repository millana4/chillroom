package chillroom.service;

import chillroom.config.RedisMetrics;
import chillroom.dto.RatingEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;


@Slf4j
@Service
@RequiredArgsConstructor
public class RatingService {
    private static final Duration TTL_KEY = Duration.ofHours(1);
    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHH");
    private final StringRedisTemplate redisTemplate;
    private final RedisMetrics redisMetrics;

    public void hit(String contentType, Long id){
        try {
            String key = currentKey(contentType);
            redisTemplate.opsForZSet().incrementScore(key, id.toString(), 1);
            redisTemplate.expire(key, TTL_KEY);
        } catch (DataAccessException e) {
            log.warn("Redis unavailable, rating wasn't upadated  {}:{} ({})", contentType, id, e.getMessage());
            redisMetrics.error("rating", "hit");
        }

    }

    public List<RatingEntry> top(String contentType, int limit) {
        try {
            Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet().reverseRangeWithScores(currentKey(contentType), 0, limit - 1);
            if (tuples == null) {
                return List.of();
            }
            return tuples.stream()
                    .map(t -> new RatingEntry(Long.valueOf(t.getValue()), t.getScore().longValue()))
                    .toList();
        } catch (DataAccessException e) {
            log.warn("Redis unavailable, rating is empty: {} ({})", contentType, e.getMessage());
            redisMetrics.error("rating", "top");
            return List.of();
        }
    }

    private String currentKey(String contentType) {
        return "top:" + contentType + ":" + LocalDateTime.now().format(HOUR_FORMAT);
    }
}
