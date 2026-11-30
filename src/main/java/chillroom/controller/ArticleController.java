package chillroom.controller;

import chillroom.dto.ArticleRequest;
import chillroom.dto.ArticleResponse;
import chillroom.service.ArticleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {
    private final ArticleService articleService;

    @GetMapping
    public List<ArticleResponse> getAll() {
        return articleService.getAll();
    }

    @GetMapping("/{id}")
    public ArticleResponse getById(@PathVariable Long id) {
        return articleService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleResponse create(@Valid @RequestBody ArticleRequest request, Principal principal) {
        return articleService.create(request, principal.getName());
    }

    @PutMapping("{/id}")
    public ArticleResponse update(@PathVariable Long id, @Valid @RequestBody ArticleRequest request, Principal principal) {
        return articleService.update(id, request, principal.getName());
    }

    @DeleteMapping("{/id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Principal principal) {
        articleService.delete(id, principal.getName());
    }
}
