package chillroom.dto;

import java.io.Serializable;
import java.util.List;

public record PodcastResponse(
        Long id,
        String title,
        String audioUrl,
        String author,
        List<EpisodeDto> episodes) implements Serializable {
}
