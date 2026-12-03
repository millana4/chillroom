package chillroom.controller;

import chillroom.dto.PodcastRequest;
import chillroom.dto.PodcastResponse;
import chillroom.service.PodcastService;
import jakarta.validation.Valid;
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

    @GetMapping
    public List<PodcastResponse> getAll() {
        return podcastService.getAll();
    }

    @GetMapping("/{id}")
    public PodcastResponse getById(@PathVariable Long id) {
        return podcastService.getById(id);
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
}
