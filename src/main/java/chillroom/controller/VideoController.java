package chillroom.controller;

import chillroom.dto.VideoRequest;
import chillroom.dto.VideoResponse;
import chillroom.service.VideoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoController {
    private final VideoService videoService;

    @GetMapping
    public List<VideoResponse> getAll() {
        return videoService.getAll();
    }

    @GetMapping("/{id}")
    public VideoResponse getById(@PathVariable Long id) {
        return videoService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VideoResponse create(@Valid @RequestBody VideoRequest request, Principal principal) {
        return videoService.create(request, principal.getName());
    }

    @PutMapping("/{id}")
    public VideoResponse update(@PathVariable Long id, @Valid @RequestBody VideoRequest request,
                                Principal principal) {
        return videoService.update(id, request, principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Principal principal) {
        videoService.delete(id, principal.getName());
    }
}
