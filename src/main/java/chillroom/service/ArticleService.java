package chillroom.service;

import chillroom.dto.ArticleRequest;
import chillroom.dto.ArticleResponse;
import chillroom.entity.Article;
import chillroom.entity.User;
import chillroom.exception.ContentNotFoundException;
import chillroom.repository.ArticleRepository;
import chillroom.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import chillroom.config.RedisConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ArticleService {
    private final ArticleRepository articleRepository;
    private final UserRepository userRepository;

    @CacheEvict(cacheNames = RedisConfig.ARTICLES_CACHE, allEntries = true)
    public ArticleResponse create(ArticleRequest request, String username) {
        User owner = userRepository.findByUsername(username).orElseThrow(() -> new BadCredentialsException("Not found"));
        Article article = new Article();
        article.setTitle(request.title());
        article.setText(request.text());
        article.setPublishedAt(LocalDateTime.now());
        article.setOwner(owner);
        return toResponse(articleRepository.save(article));
    }

    @Cacheable(cacheNames = RedisConfig.ARTICLES_CACHE, key = "#page + '-' + #size")
    public List<ArticleResponse> getAll(int page, int size) {
        return articleRepository.findAll(PageRequest.of(page, size, Sort.by("id"))).stream().map(this::toResponse).toList();
    }

    @Cacheable(cacheNames = RedisConfig.ARTICLES_CACHE, key = "#id")
    public ArticleResponse getById(Long id) {
        return toResponse(findById(id));
    }

    @CacheEvict(cacheNames = RedisConfig.ARTICLES_CACHE, allEntries = true)
    public ArticleResponse update(Long id, ArticleRequest request, String username) {
        Article article = findById(id);
        ContentAccess.checkOwner(article.getOwner(), username);
        article.setTitle(request.title());
        article.setText(request.text());
        return toResponse(article);
    }

    @CacheEvict(cacheNames = RedisConfig.ARTICLES_CACHE, allEntries = true)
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
