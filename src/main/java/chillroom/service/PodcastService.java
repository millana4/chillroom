package chillroom.service;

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

    public PodcastResponse create(PodcastRequest request, String username) {
        User owner = userRepository.findByUsername(username).orElseThrow(() -> new BadCredentialsException("User not found"));
        Podcast podcast = new Podcast();
        podcast.setTitle(request.title());
        podcast.setAudioUrl(request.audioUrl());
        podcast.setOwner(owner);
        fillEpisodes(podcast, request.episodes());
        return toResponse(podcastRepository.save(podcast));
    }

    public List<PodcastResponse> getAll() {
        return podcastRepository.findAll().stream().map(this::toResponse).toList();
    }

    public PodcastResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public PodcastResponse update(Long id, PodcastRequest request, String username) {
        Podcast podcast = findById(id);
        ContentAccess.checkOwner(podcast.getOwner(), username);
        podcast.setTitle(request.title());
        podcast.setAudioUrl(request.audioUrl());
        podcast.getEpisodes().clear();
        fillEpisodes(podcast, request.episodes());
        return toResponse(podcast);
    }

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
