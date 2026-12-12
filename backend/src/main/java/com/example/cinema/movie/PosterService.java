package com.example.cinema.movie;

import com.example.cinema.common.BadRequestException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PosterService {

    private final PosterStorage storage;
    private final AdminMovieService movies;
    private final long maxBytes;

    public PosterService(PosterStorage storage, AdminMovieService movies,
                         @Value("${app.storage.max-poster-bytes:2097152}") long maxBytes) {
        this.storage = storage;
        this.movies = movies;
        this.maxBytes = maxBytes;
    }

    public MovieResponse upload(Long movieId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Choose an image file to upload.");
        }
        if (file.getSize() > maxBytes) {
            throw new BadRequestException("That image is too large. Posters can be at most "
                    + (maxBytes / (1024 * 1024)) + " MB.");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
        PosterType type = PosterType.detect(bytes)
                .orElseThrow(() -> new BadRequestException("Only JPEG, PNG or WebP images are accepted."));

        // Our name, never the client's.
        String key = UUID.randomUUID() + "." + type.extension();

        storage.store(key, bytes);                       // 1. new file first (an orphan if 2 fails)
        try {
            return movies.replacePoster(movieId, key);   // 2. DB change in its own transaction; old file removed after commit
        } catch (RuntimeException e) {
            storage.delete(key);                         // 3. roll the file back to match the DB (e.g. unknown movie)
            throw e;
        }
    }

    public MovieResponse remove(Long movieId) {
        return movies.replacePoster(movieId, null);
    }
}