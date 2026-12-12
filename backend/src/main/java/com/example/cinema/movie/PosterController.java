package com.example.cinema.movie;

import com.example.cinema.common.ResourceNotFoundException;
import java.time.Duration;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PosterController {

    private final PosterStorage storage;

    public PosterController(PosterStorage storage) {
        this.storage = storage;
    }

    @GetMapping("/api/posters/{key}")
    public ResponseEntity<Resource> get(@PathVariable String key) {
        PosterType type = PosterType.fromKey(key).orElseThrow(() -> new ResourceNotFoundException("Poster", key));
        Resource file = storage.load(key).orElseThrow(() -> new ResourceNotFoundException("Poster", key));
        return ResponseEntity.ok()
                .contentType(type.mediaType())   // OUR type, derived from our own key
                // The key changes on every upload, so this URL's content never changes: cache it forever.
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .body(file);
    }
}