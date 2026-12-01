package chillroom.dto;

public record VideoResponse(
        Long id,
        String title,
        String url,
        Integer durationSeconds,
        String author) {
}
