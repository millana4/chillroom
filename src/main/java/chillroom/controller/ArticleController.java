package chillroom.controller;

import chillroom.dto.ArticleRequest;
import chillroom.dto.ArticleResponse;
import chillroom.service.ArticleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.security.Principal;
import java.util.List;

@Tag(name = "Articles", description = "Article management")
@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {
    private final ArticleService articleService;

    @Operation(summary = "Get all articles")
    @GetMapping
    public List<ArticleResponse> getAll() {
        return articleService.getAll();
    }

    @Operation(summary = "Get an article by id")
    @GetMapping("/{id}")
    public ArticleResponse getById(@PathVariable Long id) {
        return articleService.getById(id);
    }

    @Operation(summary = "Create an article")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleResponse create(@Valid @RequestBody ArticleRequest request, Principal principal) {
        return articleService.create(request, principal.getName());
    }

    @Operation(summary = "Update your own article")
    @PutMapping("/{id}")
    public ArticleResponse update(@PathVariable Long id, @Valid @RequestBody ArticleRequest request, Principal principal) {
        return articleService.update(id, request, principal.getName());
    }

    @Operation(summary = "Delete your own article")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Principal principal) {
        articleService.delete(id, principal.getName());
    }
}
