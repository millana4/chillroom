package chillroom.controller;

import chillroom.dto.PodcastRequest;
import chillroom.dto.PodcastResponse;
import chillroom.dto.ViewsResponse;
import chillroom.service.PodcastService;
import chillroom.service.ViewCounterService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/podcasts")
@RequiredArgsConstructor
public class PodcastController {
    private final PodcastService podcastService;
    private final ViewCounterService viewCounterService;

    @GetMapping
    public List<PodcastResponse> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "30") @Min(1) @Max(100) int size) {
        return podcastService.getAll(page, size);
    }

    @Operation(summary = "Get podcast by id")
    @GetMapping("/{id}")
    public PodcastResponse getById(@PathVariable Long id) {
        PodcastResponse podcast = podcastService.getById(id);
        viewCounterService.increment(ViewCounterService.PODCAST, id);
        return podcast;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PodcastResponse create(@Valid @RequestBody PodcastRequest request, Principal principal) {
        return  podcastService.create(request, principal.getName());
    }

    @PutMapping("/{id}")
    public PodcastResponse update(@PathVariable Long id, @Valid @RequestBody PodcastRequest request, Principal principal) {
        return podcastService.update(id, request, principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Principal principal) {
        podcastService.delete(id, principal.getName());
    }

    @Operation(summary = "Get podcast views")
    @GetMapping("/{id}/views")
    public ViewsResponse getViews(@PathVariable Long id) {
        return new ViewsResponse(viewCounterService.getViews(ViewCounterService.PODCAST, id));
    }
}
