package chillroom.controller;

import chillroom.dto.EpisodeDto;
import chillroom.dto.PodcastResponse;
import chillroom.exception.GlobalExceptionHandler;
import chillroom.service.PodcastService;
import chillroom.service.ViewCounterService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.security.Principal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PodcastControllerTest {

    @Mock
    private PodcastService podcastService;

    @Mock
    private ViewCounterService viewCounterService;

    @InjectMocks
    private PodcastController podcastController;

    private MockMvc mockMvc;

    private final Principal anna = () -> "anna";

    private final PodcastResponse response = new PodcastResponse(1L, "Title", "http://audio/1", "anna",
            List.of(new EpisodeDto("Episode 1", 100)));

    private final String body = "{\"title\":\"Title\",\"audioUrl\":\"http://audio/1\","
            + "\"episodes\":[{\"title\":\"Episode 1\",\"durationSeconds\":100}]}";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(podcastController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAllReturnsList() throws Exception {
        when(podcastService.getAll(0, 30)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/podcasts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].episodes[0].title").value("Episode 1"));
    }

    @Test
    void getByIdReturnsPodcastAndCountsView() throws Exception {
        when(podcastService.getById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/podcasts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.audioUrl").value("http://audio/1"));

        verify(viewCounterService).increment(ViewCounterService.PODCAST, 1L);
    }

    @Test
    void createReturns201() throws Exception {
        when(podcastService.create(any(), eq("anna"))).thenReturn(response);

        mockMvc.perform(post("/api/podcasts")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void createWithInvalidEpisodeReturns400() throws Exception {
        mockMvc.perform(post("/api/podcasts")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Title\",\"audioUrl\":\"http://audio/1\","
                                + "\"episodes\":[{\"title\":\"\",\"durationSeconds\":100}]}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(podcastService);
    }

    @Test
    void updateReturnsUpdatedPodcast() throws Exception {
        when(podcastService.update(eq(1L), any(), eq("anna"))).thenReturn(response);

        mockMvc.perform(put("/api/podcasts/1")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/podcasts/1").principal(anna))
                .andExpect(status().isNoContent());

        verify(podcastService).delete(1L, "anna");
    }

    @Test
    void getViewsReturnsCounter() throws Exception {
        when(viewCounterService.getViews(ViewCounterService.PODCAST, 1L)).thenReturn(9L);

        mockMvc.perform(get("/api/podcasts/1/views"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.views").value(9));
    }
}