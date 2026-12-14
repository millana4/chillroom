package chillroom.service;

import chillroom.config.RedisMetrics;
import chillroom.dto.RatingEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.DefaultTypedTuple;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;

import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ZSetOperations<String, String> zSetOperations;

    @Mock
    private RedisMetrics redisMetrics;

    @InjectMocks
    private RatingService ratingService;

    @Test
    void hitIncrementsScoreAndSetsTtl() {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);

        ratingService.hit("article", 5L);

        verify(zSetOperations).incrementScore(startsWith("top:article:"), eq("5"), eq(1.0));
        verify(redisTemplate).expire(startsWith("top:article:"), eq(Duration.ofHours(1)));
    }

    @Test
    void topMapsTuplesToEntries() {
        Set<ZSetOperations.TypedTuple<String>> tuples = new LinkedHashSet<>();
        tuples.add(new DefaultTypedTuple<>("7", 5.0));
        tuples.add(new DefaultTypedTuple<>("3", 2.0));
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.reverseRangeWithScores(startsWith("top:video:"), eq(0L), eq(9L))).thenReturn(tuples);

        List<RatingEntry> result = ratingService.top("video", 10);

        assertThat(result).containsExactly(new RatingEntry(7L, 5), new RatingEntry(3L, 2));
    }

    @Test
    void topReturnsEmptyListWhenNoData() {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.reverseRangeWithScores(startsWith("top:podcast:"), eq(0L), eq(9L))).thenReturn(null);

        assertThat(ratingService.top("podcast", 10)).isEmpty();
    }

    @Test
    void hitDoesNotThrowWhenRedisIsDown() {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.incrementScore(anyString(), anyString(), anyDouble()))
                .thenThrow(new RedisConnectionFailureException("unavalable"));
        assertThatCode(() -> ratingService.hit("article", 5L)).doesNotThrowAnyException();
        verify(redisMetrics).error("rating", "hit");
    }

    @Test
    void topReturnsEmptyListWhenRedisIsDown() {
        when(redisTemplate.opsForZSet()).thenReturn(zSetOperations);
        when(zSetOperations.reverseRangeWithScores(anyString(), eq(0L), eq(9L)))
                .thenThrow(new RedisConnectionFailureException("unavalable"));
        assertThat(ratingService.top("article", 10)).isEmpty();
        verify(redisMetrics).error("rating", "top");
    }
}