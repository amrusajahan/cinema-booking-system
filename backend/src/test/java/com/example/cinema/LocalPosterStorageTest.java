package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.cinema.movie.LocalPosterStorage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalPosterStorageTest {

    @TempDir Path dir;
    LocalPosterStorage storage;

    @BeforeEach
    void setUp() throws Exception {
        storage = new LocalPosterStorage(dir.toString());
    }

    private static String newKey() { return UUID.randomUUID() + ".png"; }

    @Test
    void storesLoadsAndDeletes() throws Exception {
        String key = newKey();
        storage.store(key, new byte[] {1, 2, 3});

        assertThat(storage.load(key)).isPresent();
        assertThat(Files.readAllBytes(dir.resolve(key))).containsExactly(1, 2, 3);

        storage.delete(key);
        assertThat(storage.load(key)).isEmpty();
        storage.delete(key);   // deleting twice is fine
    }

    @Test
    void leavesNoTemporaryFilesBehind() throws Exception {
        storage.store(newKey(), new byte[] {1});
        try (var files = Files.list(dir)) {
            assertThat(files.map(p -> p.getFileName().toString())).noneMatch(n -> n.endsWith(".tmp"));
        }
    }

    @Test
    void refusesKeysThatCouldEscapeTheDirectory() {
        assertThatThrownBy(() -> storage.store("../evil.png", new byte[] {1})).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.store("not-a-uuid.png", new byte[] {1})).isInstanceOf(IllegalArgumentException.class);
        assertThat(storage.load("../application.yml")).isEmpty();
        storage.delete("../../important.txt");   // silently ignored: only our own keys are ever deleted
    }
}