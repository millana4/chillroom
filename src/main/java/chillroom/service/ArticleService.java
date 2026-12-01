package chillroom.service;

import chillroom.dto.ArticleRequest;
import chillroom.dto.ArticleResponse;
import chillroom.entity.Article;
import chillroom.entity.User;
import chillroom.exception.ContentNotFoundException;
import chillroom.repository.ArticleRepository;
import chillroom.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ArticleService {
    private final ArticleRepository articleRepository;
    private final UserRepository userRepository;

    public ArticleResponse create(ArticleRequest request, String username) {
        User owner = userRepository.findByUsername(username).orElseThrow(() -> new BadCredentialsException("Not found"));
        Article article = new Article();
        article.setTitle(request.title());
        article.setText(request.text());
        article.setPublishedAt(LocalDateTime.now());
        article.setOwner(owner);
        return toResponse(articleRepository.save(article));
    }

    public List<ArticleResponse> getAll() {
        return articleRepository.findAll().stream().map(this::toResponse).toList();
    }

    public ArticleResponse getById(Long id) {
        return toResponse(findById(id));
    }

    public ArticleResponse update(Long id, ArticleRequest request, String username) {
        Article article = findById(id);
        ContentAccess.checkOwner(article.getOwner(), username);
        article.setTitle(request.title());
        article.setText(request.text());
        return toResponse(article);
    }

    public void delete(Long id, String username) {
        Article article = findById(id);
        ContentAccess.checkOwner(article.getOwner(), username);
        articleRepository.delete(article);
    }

    private Article findById(Long id) {
        return articleRepository.findById(id).orElseThrow(() -> new ContentNotFoundException("Article", id));
    }

    private ArticleResponse toResponse(Article article) {
        return new ArticleResponse(
                article.getId(),
                article.getTitle(),
                article.getText(),
                article.getOwner().getUsername(),
                article.getPublishedAt()
        );
    }
}
