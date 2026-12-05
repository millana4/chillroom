package chillroom.service;

import chillroom.dto.RatingEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

import static org.springframework.data.jpa.domain.AbstractPersistable_.id;

@Service
@RequiredArgsConstructor
public class RatingService {
    private static final Duration TTL_KEY = Duration.ofHours(1);
    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHH");
    private final StringRedisTemplate redisTemplate;

    public void hit(String contentType, Long id){
        String key = currentKey(contentType);
        redisTemplate.opsForZSet().incrementScore(key, id.toString(), 1);
        redisTemplate.expire(key, TTL_KEY);
    }

    public List<RatingEntry> top(String contentType, int limit) {
        Set<ZSetOperations.TypedTuple<String>> tuples = redisTemplate.opsForZSet().reverseRangeWithScores(currentKey(contentType), 0, limit - 1);
        if (tuples == null) {
            return List.of();
        }
        return tuples.stream()
                .map(t -> new RatingEntry(Long.valueOf(t.getValue()), t.getScore().longValue()))
                .toList();
    }

    private String currentKey(String contentType) {
        return "top:" + contentType + ":" + LocalDateTime.now().format(HOUR_FORMAT);
    }
}
