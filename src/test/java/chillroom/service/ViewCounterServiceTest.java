package chillroom.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ViewCounterServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private RatingService ratingService;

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
}