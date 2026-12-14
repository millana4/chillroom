package chillroom.service;

import chillroom.config.RedisConfig;
import chillroom.dto.EpisodeDto;
import chillroom.dto.PodcastResponse;
import chillroom.dto.PodcastRequest;
import chillroom.entity.Episode;
import chillroom.entity.Podcast;
import chillroom.entity.User;
import chillroom.exception.ContentNotFoundException;
import chillroom.repository.PodcastRepository;
import chillroom.repository.UserRepository;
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
public class PodcastService {
    private final PodcastRepository podcastRepository;
    private final UserRepository userRepository;

    @CacheEvict(cacheNames = RedisConfig.PODCASTS_CACHE, allEntries = true)
    public PodcastResponse create(PodcastRequest request, String username) {
        User owner = userRepository.findByUsername(username).orElseThrow(() -> new BadCredentialsException("User not found"));
        Podcast podcast = new Podcast();
        podcast.setTitle(request.title());
        podcast.setAudioUrl(request.audioUrl());
        podcast.setOwner(owner);
        fillEpisodes(podcast, request.episodes());
        return toResponse(podcastRepository.save(podcast));
    }

    @Cacheable(cacheNames = RedisConfig.PODCASTS_CACHE, key = "#page + '-' + #size")
    public List<PodcastResponse> getAll(int page, int size) {
        return podcastRepository.findAll(PageRequest.of(page, size, Sort.by("id"))).stream().map(this::toResponse).toList();
    }

    @Cacheable(cacheNames = RedisConfig.PODCASTS_CACHE, key = "#id")
    public PodcastResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @CacheEvict(cacheNames = RedisConfig.PODCASTS_CACHE, allEntries = true)
    public PodcastResponse update(Long id, PodcastRequest request, String username) {
        Podcast podcast = findById(id);
        ContentAccess.checkOwner(podcast.getOwner(), username);
        podcast.setTitle(request.title());
        podcast.setAudioUrl(request.audioUrl());
        podcast.getEpisodes().clear();
        fillEpisodes(podcast, request.episodes());
        return toResponse(podcast);
    }

    @CacheEvict(cacheNames = RedisConfig.PODCASTS_CACHE, allEntries = true)
    public void delete(Long id, String username) {
        Podcast podcast = findById(id);
        ContentAccess.checkOwner(podcast.getOwner(), username);
        podcastRepository.delete(podcast);
    }

    private Podcast findById(Long id) {
        return podcastRepository.findById(id)
                .orElseThrow(() -> new ContentNotFoundException("Podcast", id));
    }

    private void fillEpisodes(Podcast podcast, List<EpisodeDto> episodes) {
        for (EpisodeDto dto : episodes) {
            Episode episode = new Episode();
            episode.setTitle(dto.title());
            episode.setDurationSeconds(dto.durationSeconds());
            podcast.addEpisode(episode);
        }
    }

    private PodcastResponse toResponse(Podcast podcast) {
        List<EpisodeDto> episodes = podcast.getEpisodes().stream()
                .map(episode -> new EpisodeDto(episode.getTitle(), episode.getDurationSeconds()))
                .toList();
        return new PodcastResponse(
                podcast.getId(),
                podcast.getTitle(),
                podcast.getAudioUrl(),
                podcast.getOwner().getUsername(),
                episodes);
    }
}
