package chillroom.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public record ArticleResponse(
        Long id,
        String title,
        String text,
        String author,
        LocalDateTime publishedAt) implements Serializable {
}
