package chillroom.service;

import chillroom.config.RedisConfig;
import chillroom.dto.EpisodeDto;
import chillroom.dto.PodcastRequest;
import chillroom.entity.Episode;
import chillroom.entity.Podcast;
import chillroom.entity.User;
import chillroom.repository.PodcastRepository;
import chillroom.repository.UserRepository;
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

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig
class PodcastServiceCacheTest {

    @Configuration
    @EnableCaching
    static class TestConfig {

        @Bean
        PodcastRepository podcastRepository() {
            return mock(PodcastRepository.class);
        }

        @Bean
        UserRepository userRepository() {
            return mock(UserRepository.class);
        }

        @Bean
        PodcastService podcastService(PodcastRepository podcastRepository, UserRepository userRepository) {
            return new PodcastService(podcastRepository, userRepository);
        }

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager(RedisConfig.PODCASTS_CACHE);
        }
    }

    @Autowired
    private PodcastService podcastService;

    @Autowired
    private PodcastRepository podcastRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        reset(podcastRepository);
        cacheManager.getCache(RedisConfig.PODCASTS_CACHE).clear();
    }

    private Podcast podcast() {
        User owner = new User();
        owner.setUsername("anna");
        Podcast podcast = new Podcast();
        podcast.setId(1L);
        podcast.setTitle("Title");
        podcast.setAudioUrl("http://audio/1");
        podcast.setOwner(owner);
        Episode episode = new Episode();
        episode.setTitle("Episode");
        episode.setDurationSeconds(60);
        podcast.addEpisode(episode);
        return podcast;
    }

    private PodcastRequest request() {
        return new PodcastRequest("New", "http://audio/2", List.of(new EpisodeDto("Episode 1", 100)));
    }

    @Test
    void getByIdIsReadFromDatabaseOnlyOnce() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast()));

        podcastService.getById(1L);
        podcastService.getById(1L);

        verify(podcastRepository, times(1)).findById(1L);
    }

    @Test
    void getAllIsReadFromDatabaseOnlyOnce() {
        when(podcastRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(podcast())));

        podcastService.getAll(0, 30);
        podcastService.getAll(0, 30);

        verify(podcastRepository, times(1)).findAll(any(Pageable.class));
    }

    @Test
    void updateEvictsCache() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast()));

        podcastService.getById(1L);
        podcastService.update(1L, request(), "anna");
        podcastService.getById(1L);

        verify(podcastRepository, times(3)).findById(1L);
    }

    @Test
    void deleteEvictsCache() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast()));

        podcastService.getById(1L);
        podcastService.delete(1L, "anna");
        podcastService.getById(1L);

        verify(podcastRepository, times(3)).findById(1L);
    }
}