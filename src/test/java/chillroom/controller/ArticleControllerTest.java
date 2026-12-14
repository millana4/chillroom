package chillroom.controller;

import chillroom.dto.ArticleResponse;
import chillroom.exception.ContentNotFoundException;
import chillroom.exception.ForbiddenException;
import chillroom.exception.GlobalExceptionHandler;
import chillroom.service.ArticleService;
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
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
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
class ArticleControllerTest {

    @Mock
    private ArticleService articleService;

    @Mock
    private ViewCounterService viewCounterService;

    @InjectMocks
    private ArticleController articleController;

    private MockMvc mockMvc;

    private final Principal anna = () -> "anna";

    private final ArticleResponse response =
            new ArticleResponse(1L, "Title", "Text", "anna", LocalDateTime.of(2026, 1, 1, 12, 0));

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(articleController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAllReturnsList() throws Exception {
        when(articleService.getAll(0, 30)).thenReturn(List.of(response));

        mockMvc.perform(get("/api/articles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Title"));
    }

    @Test
    void getByIdReturnsArticleAndCountsView() throws Exception {
        when(articleService.getById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/articles/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.author").value("anna"));

        verify(viewCounterService).increment(ViewCounterService.ARTICLE, 1L);
    }

    @Test
    void getByIdReturns404AndDoesNotCountView() throws Exception {
        when(articleService.getById(99L)).thenThrow(new ContentNotFoundException("Article", 99L));

        mockMvc.perform(get("/api/articles/99"))
                .andExpect(status().isNotFound());

        verify(viewCounterService, never()).increment(any(), any());
    }

    @Test
    void createReturns201() throws Exception {
        when(articleService.create(any(), eq("anna"))).thenReturn(response);

        mockMvc.perform(post("/api/articles")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Title\",\"text\":\"Text\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Title"));
    }

    @Test
    void createWithBlankTitleReturns400() throws Exception {
        mockMvc.perform(post("/api/articles")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"\",\"text\":\"Text\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(articleService);
    }

    @Test
    void updateReturnsUpdatedArticle() throws Exception {
        when(articleService.update(eq(1L), any(), eq("anna"))).thenReturn(response);

        mockMvc.perform(put("/api/articles/1")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Title\",\"text\":\"Text\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void updateOfForeignArticleReturns403() throws Exception {
        when(articleService.update(eq(1L), any(), eq("anna"))).thenThrow(new ForbiddenException("This is not your content"));

        mockMvc.perform(put("/api/articles/1")
                        .principal(anna)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Title\",\"text\":\"Text\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/articles/1").principal(anna))
                .andExpect(status().isNoContent());

        verify(articleService).delete(1L, "anna");
    }

    @Test
    void getViewsReturnsCounter() throws Exception {
        when(viewCounterService.getViews(ViewCounterService.ARTICLE, 1L)).thenReturn(5L);

        mockMvc.perform(get("/api/articles/1/views"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.views").value(5));
    }
}