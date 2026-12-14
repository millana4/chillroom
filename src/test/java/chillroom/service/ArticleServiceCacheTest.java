package chillroom.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import chillroom.config.RedisConfig;
import chillroom.dto.ArticleRequest;
import chillroom.entity.Article;
import chillroom.entity.User;
import chillroom.repository.ArticleRepository;
import chillroom.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig(ArticleServiceCacheTest.TestConfig.class)
class ArticleServiceCacheTest {

    @Configuration
    @EnableCaching
    static class TestConfig {

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager(RedisConfig.ARTICLES_CACHE);
        }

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
    }

    @Autowired
    private ArticleService articleService;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private CacheManager cacheManager;

    private Article article;

    @BeforeEach
    void setUp() {
        reset(articleRepository);
        cacheManager.getCache(RedisConfig.ARTICLES_CACHE).clear();
        User owner = new User();
        owner.setUsername("anna");
        article = new Article();
        article.setTitle("Title");
        article.setText("Text");
        article.setPublishedAt(LocalDateTime.now());
        article.setOwner(owner);
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article));
    }

    @Test
    void secondReadIsServedFromCache() {
        articleService.getById(1L);
        articleService.getById(1L);

        verify(articleRepository, times(1)).findById(1L);
    }

    @Test
    void updateClearsCache() {
        articleService.getById(1L);
        articleService.update(1L, new ArticleRequest("New", "New text"), "anna");
        articleService.getById(1L);

        verify(articleRepository, times(3)).findById(1L);
    }

    @Test
    void listPagesAreCachedSeparately() {
        when(articleRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(article)));

        articleService.getAll(0, 30);
        articleService.getAll(0, 30);
        articleService.getAll(1, 30);

        verify(articleRepository, times(2)).findAll(any(Pageable.class));
    }
}
