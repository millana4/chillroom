package chillroom.service;

import chillroom.config.RedisConfig;
import chillroom.dto.VideoRequest;
import chillroom.entity.User;
import chillroom.entity.Video;
import chillroom.repository.UserRepository;
import chillroom.repository.VideoRepository;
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
class VideoServiceCacheTest {

    @Configuration
    @EnableCaching
    static class TestConfig {

        @Bean
        VideoRepository videoRepository() {
            return mock(VideoRepository.class);
        }

        @Bean
        UserRepository userRepository() {
            return mock(UserRepository.class);
        }

        @Bean
        VideoService videoService(VideoRepository videoRepository, UserRepository userRepository) {
            return new VideoService(videoRepository, userRepository);
        }

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager(RedisConfig.VIDEOS_CACHE);
        }
    }

    @Autowired
    private VideoService videoService;

    @Autowired
    private VideoRepository videoRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void setUp() {
        reset(videoRepository);
        cacheManager.getCache(RedisConfig.VIDEOS_CACHE).clear();
    }

    private Video video() {
        User owner = new User();
        owner.setUsername("anna");
        Video video = new Video();
        video.setId(1L);
        video.setTitle("Title");
        video.setUrl("http://video/1");
        video.setDurationSeconds(120);
        video.setOwner(owner);
        return video;
    }

    @Test
    void getByIdIsReadFromDatabaseOnlyOnce() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video()));

        videoService.getById(1L);
        videoService.getById(1L);

        verify(videoRepository, times(1)).findById(1L);
    }

    @Test
    void getAllIsReadFromDatabaseOnlyOnce() {
        when(videoRepository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(List.of(video())));

        videoService.getAll(0, 30);
        videoService.getAll(0, 30);

        verify(videoRepository, times(1)).findAll(any(Pageable.class));
    }

    @Test
    void updateEvictsCache() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video()));

        videoService.getById(1L);
        videoService.update(1L, new VideoRequest("New", "http://video/2", 200), "anna");
        videoService.getById(1L);

        verify(videoRepository, times(3)).findById(1L);
    }

    @Test
    void deleteEvictsCache() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video()));

        videoService.getById(1L);
        videoService.delete(1L, "anna");
        videoService.getById(1L);

        verify(videoRepository, times(3)).findById(1L);
    }
}