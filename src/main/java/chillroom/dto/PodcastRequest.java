package chillroom.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record PodcastRequest(
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 255) String audioUrl,
        @NotNull @Valid List<EpisodeDto> episodes
) {
}
