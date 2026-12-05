package chillroom.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ViewCounterService {
    public static final String ARTICLE = "article";
    public static final String VIDEO = "video";
    public static final String PODCAST = "podcast";
    private  final StringRedisTemplate redisTemplate;
    private final RatingService ratingService;

    public long increment(String contentType, Long id) {
        Long views = redisTemplate.opsForValue().increment(key(contentType, id));
        ratingService.hit(contentType, id);
        return views == null ? 0 : views;
    }

    public long getViews(String contentType, Long id) {
        String value = redisTemplate.opsForValue().get(key(contentType, id));
        return value == null ? 0 : Long.parseLong(value);
    }

    private String key(String contentType, Long id) {
        return "views:" + contentType + ":" + id;
    }
}
