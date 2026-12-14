package chillroom.service;

import chillroom.config.CacheErrorConfig;
import chillroom.config.RedisConfig;
import chillroom.config.RedisMetrics;
import chillroom.dto.ArticleRequest;
import chillroom.dto.ArticleResponse;
import chillroom.entity.Article;
import chillroom.entity.User;
import chillroom.repository.ArticleRepository;
import chillroom.repository.UserRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@SpringJUnitConfig
class ArticleServiceRedisDownTest {

    @Configuration
    @EnableCaching
    @Import(CacheErrorConfig.class)
    static class TestConfig {

        @Bean
        ArticleRepository articleRepository() {
            return mock(ArticleRepository.class);
        }

        @Bean
        UserRepository userRepository() {
            return mock(UserRepository.class);
        }

        @Bean
        ArticleService articleService(ArticleRepository articleRepository, UserRepository userRepository) {
            return new ArticleService(articleRepository, userRepository);
        }

        @Bean
        CacheManager cacheManager() {
            return new BrokenCacheManager();
        }

        @Bean
        RedisMetrics redisMetrics() {
            return new RedisMetrics(new SimpleMeterRegistry());
        }
    }

    static class BrokenCacheManager implements CacheManager {
        private final BrokenCache cache = new BrokenCache();

        @Override
        public Cache getCache(String name) {
            return cache;
        }

        @Override
        public Collection<String> getCacheNames() {
            return List.of(RedisConfig.ARTICLES_CACHE);
        }
    }

    static class BrokenCache implements Cache {
        private RuntimeException down() {
            return new RuntimeException("Redis unavalable");
        }

        @Override
        public String getName() {
            return RedisConfig.ARTICLES_CACHE;
        }

        @Override
        public Object getNativeCache() {
            return this;
        }

        @Override
        public ValueWrapper get(Object key) {
            throw down();
        }

        @Override
        public <T> T get(Object key, Class<T> type) {
            throw down();
        }

        @Override
        public <T> T get(Object key, Callable<T> valueLoader) {
            throw down();
        }

        @Override
        public void put(Object key, Object value) {
            throw down();
        }

        @Override
        public void evict(Object key) {
            throw down();
        }

        @Override
        public void clear() {
            throw down();
        }
    }

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleRepository articleRepository;

    private Article article() {
        User owner = new User();
        owner.setUsername("anna");
        Article article = new Article();
        article.setId(1L);
        article.setTitle("Title");
        article.setText("Text");
        article.setPublishedAt(LocalDateTime.now());
        article.setOwner(owner);
        return article;
    }

    @Test
    void readsFromDatabaseWhenCacheIsDown() {
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article()));

        ArticleResponse response = articleService.getById(1L);

        assertThat(response.title()).isEqualTo("Title");
    }

    @Test
    void listIsReadFromDatabaseWhenCacheIsDown() {
        when(articleRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(article())));

        assertThat(articleService.getAll(0, 20)).hasSize(1);
    }

    @Test
    void updateSucceedsWhenCacheEvictFails() {
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article()));

        ArticleResponse response = articleService.update(1L, new ArticleRequest("New", "New text"), "anna");

        assertThat(response.title()).isEqualTo("New");
    }
}