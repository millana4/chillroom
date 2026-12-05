package chillroom.controller;

import chillroom.dto.VideoRequest;
import chillroom.dto.VideoResponse;
import chillroom.dto.ViewsResponse;
import chillroom.service.VideoService;
import chillroom.service.ViewCounterService;
import io.swagger.v3.oas.annotations.Operation;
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
    private final ViewCounterService viewCounterService;

    @GetMapping
    public List<VideoResponse> getAll() {
        return videoService.getAll();
    }

    @Operation(summary = "Get video by id")
    @GetMapping("/{id}")
    public VideoResponse getById(@PathVariable Long id) {
        VideoResponse video = videoService.getById(id);
        viewCounterService.increment(ViewCounterService.VIDEO, id);
        return video;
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

    @Operation(summary = "Get video views")
    @GetMapping("/{id}/views")
    public ViewsResponse getViews(@PathVariable Long id) {
        return new ViewsResponse(viewCounterService.getViews(ViewCounterService.VIDEO, id));
    }
}
