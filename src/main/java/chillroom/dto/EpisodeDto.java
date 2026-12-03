package chillroom.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.io.Serializable;

public record EpisodeDto(
        @NotBlank @Size(max = 255) String title,
        @NotNull @Positive Integer durationSeconds) implements Serializable {
}
