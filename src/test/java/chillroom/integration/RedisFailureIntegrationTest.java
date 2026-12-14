package chillroom.integration;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

class RedisFailureIntegrationTest extends IntegrationTestBase {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void redisWorks_articleIsCachedAndViewsAreCounted() {
        long id = createArticle(newUserToken());

        assertThat(send(GET, ARTICLES + "/" + id, null, null).status()).isEqualTo(200);

        assertThat(redisTemplate.hasKey("articles::" + id)).isTrue();
        assertThat(views(id)).isGreaterThanOrEqualTo(1);
    }

    @Test
    void redisHung_readsStillWork() {
        long id = createArticle(newUserToken());
        double errorsBefore = redisErrors();

        pauseRedis();
        try {
            long start = System.nanoTime();
            Reply article = send(GET, ARTICLES + "/" + id, null, null);
            Reply list = send(GET, ARTICLES, null, null);
            Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

            assertThat(article.status()).isEqualTo(200);
            assertThat(list.status()).isEqualTo(200);
            assertThat(elapsed).isLessThan(Duration.ofSeconds(5));
            assertThat(views(id)).isZero();
            assertThat(send(GET, RATING, null, null).body()).isEqualTo("[]");
            assertThat(redisErrors()).isGreaterThan(errorsBefore);
        } finally {
            unpauseRedis();
        }
    }

    @Test
    void redisHung_writesStillWork() {
        String token = newUserToken();
        long id = createArticle(token);

        pauseRedis();
        try {
            assertSuccess(send(POST, ARTICLES, token, ARTICLE_JSON));
            assertSuccess(send(PUT, ARTICLES + "/" + id, token, ARTICLE_JSON));
            assertSuccess(send(DELETE, ARTICLES + "/" + id, token, null));
        } finally {
            unpauseRedis();
        }
    }

    @Test
    void redisReturned_cacheAndCountersWorkAgain() {
        long id = createArticle(newUserToken());

        pauseRedis();
        try {
            assertThat(send(GET, ARTICLES + "/" + id, null, null).status()).isEqualTo(200);
        } finally {
            unpauseRedis();
        }

        assertThat(send(GET, ARTICLES + "/" + id, null, null).status()).isEqualTo(200);
        assertThat(redisTemplate.hasKey("articles::" + id)).isTrue();
        assertThat(views(id)).isGreaterThanOrEqualTo(1);
    }

    private double redisErrors() {
        return meterRegistry.find("redis.errors").counters().stream()
                .mapToDouble(Counter::count)
                .sum();
    }
}