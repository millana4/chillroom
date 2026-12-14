package chillroom.controller;

import chillroom.dto.VideoRequest;
import chillroom.dto.VideoResponse;
import chillroom.dto.ViewsResponse;
import chillroom.service.VideoService;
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
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoController {
    private final VideoService videoService;
    private final ViewCounterService viewCounterService;

    @GetMapping
    public List<VideoResponse> getAll(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "30") @Min(1) @Max(100) int size) {
        return videoService.getAll(page, size);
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
