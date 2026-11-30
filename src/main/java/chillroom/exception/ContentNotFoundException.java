package chillroom.exception;

public class ContentNotFoundException extends RuntimeException {
    public ContentNotFoundException(String type, Long id) {
        super(type + "Content not found " + id);
    }
}
