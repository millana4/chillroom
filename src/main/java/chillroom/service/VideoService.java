package chillroom.service;

import chillroom.config.RedisConfig;
import chillroom.dto.VideoRequest;
import chillroom.dto.VideoResponse;
import chillroom.entity.User;
import chillroom.entity.Video;
import chillroom.repository.UserRepository;
import chillroom.repository.VideoRepository;
import chillroom.exception.ContentNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class VideoService {
    private final VideoRepository videoRepository;
    private final UserRepository userRepository;

    @CacheEvict(cacheNames = RedisConfig.VIDEOS_CACHE, allEntries = true)
    public VideoResponse create(VideoRequest request, String username) {
        User owner = userRepository.findByUsername(username).orElseThrow(() -> new BadCredentialsException("User not found"));
        Video video = new Video();
        video.setTitle(request.title());
        video.setUrl(request.url());
        video.setDurationSeconds(request.durationSeconds());
        video.setOwner(owner);
        return toResponse(videoRepository.save(video));
    }

    @Cacheable(cacheNames = RedisConfig.VIDEOS_CACHE, key = "#page + '-' + #size")
    public List<VideoResponse> getAll(int page, int size) {
        return videoRepository.findAll(PageRequest.of(page, size, Sort.by("id"))).stream().map(this::toResponse).toList();
    }

    @Cacheable(cacheNames = RedisConfig.VIDEOS_CACHE, key = "#id")
    public VideoResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @CacheEvict(cacheNames = RedisConfig.VIDEOS_CACHE, allEntries = true)
    public VideoResponse update(Long id, VideoRequest request, String username) {
        Video video = findById(id);
        ContentAccess.checkOwner(video.getOwner(), username);
        video.setTitle(request.title());
        video.setUrl(request.url());
        video.setDurationSeconds(request.durationSeconds());
        return toResponse(video);
    }

    @CacheEvict(cacheNames = RedisConfig.VIDEOS_CACHE, allEntries = true)
    public void delete(Long id, String username) {
        Video video = findById(id);
        ContentAccess.checkOwner(video.getOwner(), username);
        videoRepository.delete(video);
    }

    private Video findById(Long id) {
        return videoRepository.findById(id)
                .orElseThrow(() -> new ContentNotFoundException("Video", id));
    }

    private VideoResponse toResponse(Video video) {
        return new VideoResponse(
                video.getId(),
                video.getTitle(),
                video.getUrl(),
                video.getDurationSeconds(),
                video.getOwner().getUsername());
    }
}
