package chillroom.service;

import chillroom.dto.EpisodeDto;
import chillroom.dto.PodcastRequest;
import chillroom.dto.PodcastResponse;
import chillroom.entity.Episode;
import chillroom.entity.Podcast;
import chillroom.entity.User;
import chillroom.exception.ContentNotFoundException;
import chillroom.exception.ForbiddenException;
import chillroom.repository.PodcastRepository;
import chillroom.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.BadCredentialsException;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PodcastServiceTest {

    @Mock
    private PodcastRepository podcastRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private PodcastService podcastService;

    private User user(String username) {
        User user = new User();
        user.setId(1L);
        user.setUsername(username);
        user.setPassword("secret");
        return user;
    }

    private Podcast podcast(Long id, String title, User owner) {
        Podcast podcast = new Podcast();
        podcast.setId(id);
        podcast.setTitle(title);
        podcast.setAudioUrl("http://audio/" + id);
        podcast.setOwner(owner);
        Episode episode = new Episode();
        episode.setTitle("Old episode");
        episode.setDurationSeconds(60);
        podcast.addEpisode(episode);
        return podcast;
    }

    private PodcastRequest request() {
        return new PodcastRequest("New title", "http://audio/new", List.of(
                new EpisodeDto("Episode 1", 100),
                new EpisodeDto("Episode 2", 200)));
    }

    @Test
    void createSavesPodcastWithEpisodes() {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user("anna")));
        when(podcastRepository.save(any(Podcast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PodcastResponse response = podcastService.create(request(), "anna");

        assertThat(response.title()).isEqualTo("New title");
        assertThat(response.author()).isEqualTo("anna");
        assertThat(response.episodes()).extracting(EpisodeDto::title).containsExactly("Episode 1", "Episode 2");
        assertThat(response.episodes()).extracting(EpisodeDto::durationSeconds).containsExactly(100, 200);
    }

    @Test
    void createLinksEpisodesToPodcast() {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user("anna")));
        when(podcastRepository.save(any(Podcast.class))).thenAnswer(invocation -> invocation.getArgument(0));

        podcastService.create(request(), "anna");

        ArgumentCaptor<Podcast> captor = ArgumentCaptor.forClass(Podcast.class);
        verify(podcastRepository).save(captor.capture());
        Podcast saved = captor.getValue();
        assertThat(saved.getEpisodes()).hasSize(2);
        assertThat(saved.getEpisodes()).allMatch(episode -> episode.getPodcast() == saved);
    }

    @Test
    void createWithUnknownUserThrows() {
        when(userRepository.findByUsername("name")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.create(request(), "name"))
                .isInstanceOf(BadCredentialsException.class);

        verify(podcastRepository, never()).save(any());
    }

    @Test
    void getAllReturnsAllPodcasts() {
        User anna = user("anna");
        when(podcastRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(podcast(1L, "First", anna), podcast(2L, "Second", anna))));

        List<PodcastResponse> result = podcastService.getAll(0, 30);
        assertThat(result).extracting(PodcastResponse::title).containsExactly("First", "Second");
    }

    @Test
    void getByIdReturnsPodcastWithEpisodes() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast(1L, "First", user("anna"))));

        PodcastResponse response = podcastService.getById(1L);

        assertThat(response.episodes()).extracting(EpisodeDto::title).containsExactly("Old episode");
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(podcastRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> podcastService.getById(99L))
                .isInstanceOf(ContentNotFoundException.class);
    }

    @Test
    void updateReplacesFieldsAndEpisodes() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast(1L, "Old", user("anna"))));

        PodcastResponse response = podcastService.update(1L, request(), "anna");

        assertThat(response.title()).isEqualTo("New title");
        assertThat(response.audioUrl()).isEqualTo("http://audio/new");
        assertThat(response.episodes()).extracting(EpisodeDto::title).containsExactly("Episode 1", "Episode 2");
    }

    @Test
    void updateByAnotherUserThrowsForbidden() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast(1L, "Old", user("anna"))));

        assertThatThrownBy(() -> podcastService.update(1L, request(), "bob"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void deleteRemovesPodcastForOwner() {
        Podcast existing = podcast(1L, "Old", user("anna"));
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(existing));

        podcastService.delete(1L, "anna");

        verify(podcastRepository).delete(existing);
    }

    @Test
    void deleteByAnotherUserThrowsForbidden() {
        when(podcastRepository.findById(1L)).thenReturn(Optional.of(podcast(1L, "Old", user("anna"))));

        assertThatThrownBy(() -> podcastService.delete(1L, "2"))
                .isInstanceOf(ForbiddenException.class);

        verify(podcastRepository, never()).delete(any(Podcast.class));
    }
}