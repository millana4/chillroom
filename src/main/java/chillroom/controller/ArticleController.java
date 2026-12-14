package chillroom.controller;

import chillroom.dto.ArticleRequest;
import chillroom.dto.ArticleResponse;
import chillroom.dto.ViewsResponse;
import chillroom.service.ArticleService;
import chillroom.service.ViewCounterService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
    private final ViewCounterService viewCounterService;

    @Operation(summary = "Get all articles")
    @GetMapping
    public List<ArticleResponse> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "30") @Min(1) @Max(100) int size) {
        return articleService.getAll(page, size);
    }

    @Operation(summary = "Get an article by id")
    @GetMapping("/{id}")
    public ArticleResponse getById(@PathVariable Long id) {
        ArticleResponse article = articleService.getById(id);
        viewCounterService.increment(ViewCounterService.ARTICLE, id);
        return article;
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

    @Operation(summary = "Get number of views of articles")
    @GetMapping("/{id}/views")
    public ViewsResponse getViews(@PathVariable Long id) {
        return new ViewsResponse(viewCounterService.getViews(ViewCounterService.ARTICLE, id));
    }
}
