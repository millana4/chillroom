package chillroom.service;

import chillroom.dto.ArticleResponse;
import chillroom.dto.VideoRequest;
import chillroom.dto.VideoResponse;
import chillroom.entity.User;
import chillroom.entity.Video;
import chillroom.exception.ContentNotFoundException;
import chillroom.exception.ForbiddenException;
import chillroom.repository.UserRepository;
import chillroom.repository.VideoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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
class VideoServiceTest {

    @Mock
    private VideoRepository videoRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private VideoService videoService;

    private User user(String username) {
        User user = new User();
        user.setId(1L);
        user.setUsername(username);
        user.setPassword("secret");
        return user;
    }

    private Video video(Long id, String title, User owner) {
        Video video = new Video();
        video.setId(id);
        video.setTitle(title);
        video.setUrl("http://video/" + id);
        video.setDurationSeconds(120);
        video.setOwner(owner);
        return video;
    }

    @Test
    void createSavesVideoAndReturnsResponse() {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user("anna")));
        when(videoRepository.save(any(Video.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VideoResponse response = videoService.create(new VideoRequest("Title", "http://video/new", 300), "anna");

        assertThat(response.title()).isEqualTo("Title");
        assertThat(response.url()).isEqualTo("http://video/new");
        assertThat(response.durationSeconds()).isEqualTo(300);
        assertThat(response.author()).isEqualTo("anna");
    }

    @Test
    void createWithUnknownUserThrows() {
        when(userRepository.findByUsername("name")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.create(new VideoRequest("Title", "http://video/new", 300), "name"))
                .isInstanceOf(BadCredentialsException.class);

        verify(videoRepository, never()).save(any());
    }

    @Test
    void getAllReturnsAllVideos() {
        User anna = user("anna");
        when(videoRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(video(1L, "First", anna), video(2L, "Second", anna))));

        List<VideoResponse> result = videoService.getAll(0, 30);
        assertThat(result).extracting(VideoResponse::title).containsExactly("First", "Second");
    }

    @Test
    void getByIdReturnsVideo() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video(1L, "First", user("anna"))));

        VideoResponse response = videoService.getById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.author()).isEqualTo("anna");
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(videoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> videoService.getById(99L))
                .isInstanceOf(ContentNotFoundException.class);
    }

    @Test
    void updateChangesFieldsForOwner() {
        Video existing = video(1L, "Old", user("anna"));
        when(videoRepository.findById(1L)).thenReturn(Optional.of(existing));

        VideoResponse response = videoService.update(1L, new VideoRequest("New", "http://video/changed", 500), "anna");

        assertThat(response.title()).isEqualTo("New");
        assertThat(response.url()).isEqualTo("http://video/changed");
        assertThat(response.durationSeconds()).isEqualTo(500);
    }

    @Test
    void updateByAnotherUserThrowsForbidden() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video(1L, "Old", user("anna"))));

        assertThatThrownBy(() -> videoService.update(1L, new VideoRequest("New", "http://video/changed", 500), "bob"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void deleteRemovesVideoForOwner() {
        Video existing = video(1L, "Old", user("anna"));
        when(videoRepository.findById(1L)).thenReturn(Optional.of(existing));

        videoService.delete(1L, "anna");

        verify(videoRepository).delete(existing);
    }

    @Test
    void deleteByAnotherUserThrowsForbidden() {
        when(videoRepository.findById(1L)).thenReturn(Optional.of(video(1L, "Old", user("anna"))));

        assertThatThrownBy(() -> videoService.delete(1L, "2"))
                .isInstanceOf(ForbiddenException.class);

        verify(videoRepository, never()).delete(any(Video.class));
    }
}