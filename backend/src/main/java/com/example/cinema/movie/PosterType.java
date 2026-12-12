package com.example.cinema.movie;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;
import org.springframework.http.MediaType;

/** The only image formats we accept, recognised by magic bytes, never by filename or client headers. */
public enum PosterType {
    JPEG("jpg", MediaType.IMAGE_JPEG),
    PNG("png", MediaType.IMAGE_PNG),
    WEBP("webp", MediaType.parseMediaType("image/webp"));

    private final String extension;
    private final MediaType mediaType;

    PosterType(String extension, MediaType mediaType) {
        this.extension = extension;
        this.mediaType = mediaType;
    }

    public String extension() { return extension; }
    public MediaType mediaType() { return mediaType; }

    public static Optional<PosterType> detect(byte[] b) {
        if (b == null) return Optional.empty();
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return Optional.of(JPEG);
        }
        byte[] pngSignature = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        if (b.length >= 8 && Arrays.equals(Arrays.copyOfRange(b, 0, 8), pngSignature)) {
            return Optional.of(PNG);
        }
        // WebP is a RIFF container: "RIFF" + 4 size bytes + "WEBP"
        if (b.length >= 12
                && "RIFF".equals(new String(b, 0, 4, StandardCharsets.US_ASCII))
                && "WEBP".equals(new String(b, 8, 4, StandardCharsets.US_ASCII))) {
            return Optional.of(WEBP);
        }
        return Optional.empty();
    }

    /** The type implied by one of OUR keys ("uuid.png"); used when serving. */
    public static Optional<PosterType> fromKey(String key) {
        if (key == null) return Optional.empty();
        return Arrays.stream(values()).filter(t -> key.endsWith("." + t.extension)).findFirst();
    }
}