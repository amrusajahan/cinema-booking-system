package com.example.cinema.movie;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

@Component
public class LocalPosterStorage implements PosterStorage {

    private static final Logger log = LoggerFactory.getLogger(LocalPosterStorage.class);

    // Exactly what PosterService generates: a UUID plus a known extension. Nothing else is ever touched.
    private static final Pattern VALID_KEY =
            Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)");

    private final Path root;

    public LocalPosterStorage(@Value("${app.storage.posters-dir}") String directory) throws IOException {
        this.root = Path.of(directory).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    @Override
    public void store(String key, byte[] content) {
        Path target = resolve(key);
        try {
            // Write to a temp file, then move: a reader never sees a half-written poster.
            Path temp = Files.createTempFile(root, "upload-", ".tmp");
            try {
                Files.write(temp, content);
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temp);   // no-op after a successful move
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store poster " + key, e);
        }
    }

    @Override
    public Optional<Resource> load(String key) {
        if (!VALID_KEY.matcher(key).matches()) {
            return Optional.empty();
        }
        Path file = resolve(key);
        return Files.isRegularFile(file) ? Optional.of(new FileSystemResource(file)) : Optional.empty();
    }

    @Override
    public void delete(String key) {
        if (key == null || !VALID_KEY.matcher(key).matches()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            log.warn("Could not delete poster file {}", key, e);
        }
    }

    // Two independent defences: the strict regex above, then a containment check after resolving.
    private Path resolve(String key) {
        if (!VALID_KEY.matcher(key).matches()) {
            throw new IllegalArgumentException("Invalid poster key");
        }
        Path path = root.resolve(key).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Invalid poster key");
        }
        return path;
    }
}