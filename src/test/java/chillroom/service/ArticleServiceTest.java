package chillroom.service;

import chillroom.dto.ArticleRequest;
import chillroom.dto.ArticleResponse;
import chillroom.entity.Article;
import chillroom.entity.User;
import chillroom.exception.ContentNotFoundException;
import chillroom.exception.ForbiddenException;
import chillroom.repository.ArticleRepository;
import chillroom.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.BadCredentialsException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private ArticleRepository articleRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ArticleService articleService;

    private User user(String username) {
        User user = new User();
        user.setId(1L);
        user.setUsername(username);
        user.setPassword("secret");
        return user;
    }

    private Article article(Long id, String title, User owner) {
        Article article = new Article();
        article.setId(id);
        article.setTitle(title);
        article.setText("Text");
        article.setPublishedAt(LocalDateTime.now());
        article.setOwner(owner);
        return article;
    }

    @Test
    void createSavesArticleAndReturnsResponse() {
        when(userRepository.findByUsername("anna")).thenReturn(Optional.of(user("anna")));
        when(articleRepository.save(any(Article.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ArticleResponse response = articleService.create(new ArticleRequest("Title", "Text"), "anna");

        assertThat(response.title()).isEqualTo("Title");
        assertThat(response.text()).isEqualTo("Text");
        assertThat(response.author()).isEqualTo("anna");
        assertThat(response.publishedAt()).isNotNull();
    }

    @Test
    void createWithUnknownUserThrows() {
        when(userRepository.findByUsername("name")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.create(new ArticleRequest("Title", "Text"), "name"))
                .isInstanceOf(BadCredentialsException.class);

        verify(articleRepository, never()).save(any());
    }

    @Test
    void getAllReturnsAllArticles() {
        User anna = user("anna");
        when(articleRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(article(1L, "First", anna), article(2L, "Second", anna))));

        List<ArticleResponse> result = articleService.getAll(0, 30);

        assertThat(result).extracting(ArticleResponse::title).containsExactly("First", "Second");
    }

    @Test
    void getByIdReturnsArticle() {
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article(1L, "First", user("anna"))));

        ArticleResponse response = articleService.getById(1L);

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.author()).isEqualTo("anna");
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(articleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> articleService.getById(99L))
                .isInstanceOf(ContentNotFoundException.class);
    }

    @Test
    void updateChangesFieldsForOwner() {
        Article existing = article(1L, "Old", user("anna"));
        when(articleRepository.findById(1L)).thenReturn(Optional.of(existing));

        ArticleResponse response = articleService.update(1L, new ArticleRequest("New", "New text"), "anna");

        assertThat(response.title()).isEqualTo("New");
        assertThat(response.text()).isEqualTo("New text");
        assertThat(existing.getTitle()).isEqualTo("New");
    }

    @Test
    void updateByAnotherUserThrowsForbidden() {
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article(1L, "Old", user("anna"))));

        assertThatThrownBy(() -> articleService.update(1L, new ArticleRequest("New", "New text"), "2"))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void deleteRemovesArticleForOwner() {
        Article existing = article(1L, "Old", user("anna"));
        when(articleRepository.findById(1L)).thenReturn(Optional.of(existing));

        articleService.delete(1L, "anna");

        verify(articleRepository).delete(existing);
    }

    @Test
    void deleteByAnotherUserThrowsForbidden() {
        when(articleRepository.findById(1L)).thenReturn(Optional.of(article(1L, "Old", user("anna"))));

        assertThatThrownBy(() -> articleService.delete(1L, "bob"))
                .isInstanceOf(ForbiddenException.class);

        verify(articleRepository, never()).delete(any(Article.class));
    }
}