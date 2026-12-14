package chillroom.controller;

import chillroom.dto.VideoResponse;
import chillroom.exception.GlobalExceptionHandler;
import chillroom.service.VideoService;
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
class VideoControllerTest {

    @Mock
    private VideoService videoService;

    @Mock
    private ViewCounterService viewCounterService;

    @InjectMocks
    private VideoController videoController;

    private MockMvc mockMvc;

    private final Principal anna = () -> "anna";

    private final VideoResponse response = new VideoResponse(1L, "Title", "http://video/1", 120, "anna");

    private final String body = "{\"title\":\"Title\",\"url\":\"http://video/1\",\"durationSeconds\":120}";

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(videoController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAllReturnsList() throws Exception {
        when(videoService.getAll(0, 30)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/videos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Title"));
    }

    @Test
    void getByIdReturnsVideoAndCountsView() throws Exception {
        when(videoService.getById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/videos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("http://video/1"));

        verify(viewCounterService).increment(ViewCounterService.VIDEO, 1L);
    }

    @Test
    void createReturns201() throws Exception {
        when(videoService.create(any(), eq("anna"))).thenReturn(response);

        mockMvc.perform(post("/api/videos")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    void createWithZeroDurationReturns400() throws Exception {
        mockMvc.perform(post("/api/videos")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Title\",\"url\":\"http://video/1\",\"durationSeconds\":0}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(videoService);
    }

    @Test
    void updateReturnsUpdatedVideo() throws Exception {
        when(videoService.update(eq(1L), any(), eq("anna"))).thenReturn(response);

        mockMvc.perform(put("/api/videos/1")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/videos/1").principal(anna))
                .andExpect(status().isNoContent());

        verify(videoService).delete(1L, "anna");
    }

    @Test
    void getViewsReturnsCounter() throws Exception {
        when(viewCounterService.getViews(ViewCounterService.VIDEO, 1L)).thenReturn(4L);

        mockMvc.perform(get("/api/videos/1/views"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.views").value(4));
    }
}