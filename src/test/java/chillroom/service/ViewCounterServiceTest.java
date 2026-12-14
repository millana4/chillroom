package chillroom.service;

import chillroom.config.RedisMetrics;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

@ExtendWith(MockitoExtension.class)
class ViewCounterServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private RatingService ratingService;

    @Mock
    private RedisMetrics redisMetrics;

    @InjectMocks
    private ViewCounterService viewCounterService;

    @Test
    void incrementReturnsNewValueAndRecordsHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("views:article:5")).thenReturn(3L);

        long views = viewCounterService.increment(ViewCounterService.ARTICLE, 5L);

        assertThat(views).isEqualTo(3);
        verify(ratingService).hit("article", 5L);
    }

    @Test
    void incrementReturnsZeroWhenRedisReturnsNull() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("views:video:2")).thenReturn(null);

        assertThat(viewCounterService.increment(ViewCounterService.VIDEO, 2L)).isZero();
    }

    @Test
    void getViewsParsesStoredValue() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("views:podcast:7")).thenReturn("12");

        assertThat(viewCounterService.getViews(ViewCounterService.PODCAST, 7L)).isEqualTo(12);
    }

    @Test
    void getViewsReturnsZeroWhenKeyIsMissing() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("views:article:1")).thenReturn(null);

        assertThat(viewCounterService.getViews(ViewCounterService.ARTICLE, 1L)).isZero();
    }

    @Test
    void incrementReturnsZeroAndSkipsRatingWhenRedisIsDown() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment("views:article:5")).thenThrow(new RedisConnectionFailureException("unavailable"));
        assertThat(viewCounterService.increment(ViewCounterService.ARTICLE, 5L)).isZero();
        verify(ratingService, never()).hit(any(), any());
        verify(redisMetrics).error("counter", "increment");
    }

    @Test
    void getViewsReturnsZeroWhenRedisIsDown() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get("views:article:5")).thenThrow(new RedisConnectionFailureException("unavailable"));
        assertThat(viewCounterService.getViews(ViewCounterService.ARTICLE, 5L)).isZero();
        verify(redisMetrics).error("counter", "get");
    }
}