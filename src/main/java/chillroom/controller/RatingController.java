package chillroom.controller;

import chillroom.dto.RatingEntry;
import chillroom.service.RatingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/rating")
@RequiredArgsConstructor
@Tag(name = "Rating")
public class RatingController {
    private static final int TOP_QUANTITY = 10;
    private final RatingService ratingService;

    @GetMapping("/{type}")
    @Operation(summary = "Top-10 content")
    public List<RatingEntry> top(@PathVariable String type) {
        return ratingService.top(type, TOP_QUANTITY);
    }
}
