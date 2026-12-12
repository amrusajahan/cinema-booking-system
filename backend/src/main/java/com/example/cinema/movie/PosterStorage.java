package com.example.cinema.movie;

import java.util.Optional;
import org.springframework.core.io.Resource;

/** Where poster bytes live. Local disk today; an S3 implementation would be a drop-in replacement. */
public interface PosterStorage {

    /** Stores the bytes under a key WE generated. */
    void store(String key, byte[] content);

    Optional<Resource> load(String key);

    /** Best effort: a missing file or an I/O problem is logged, never thrown (an orphan file is harmless). */
    void delete(String key);
}