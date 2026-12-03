package chillroom.dto;

import java.io.Serializable;

public record VideoResponse(
        Long id,
        String title,
        String url,
        Integer durationSeconds,
        String author) implements Serializable {
}
