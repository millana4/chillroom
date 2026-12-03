package chillroom.dto;

import java.util.List;

public record PodcastResponse(
        Long id,
        String title,
        String audioUrl,
        String author,
        List<EpisodeDto> episodes) {
}
