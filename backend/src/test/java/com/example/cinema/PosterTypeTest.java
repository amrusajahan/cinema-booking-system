package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.movie.PosterType;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PosterTypeTest {

    @Test
    void recognisesImagesByTheirFirstBytes() {
        assertThat(PosterType.detect(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00})).contains(PosterType.JPEG);
        assertThat(PosterType.detect(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0})).contains(PosterType.PNG);
        assertThat(PosterType.detect("RIFF....WEBPVP8 ".getBytes(StandardCharsets.US_ASCII))).contains(PosterType.WEBP);
    }

    @Test
    void rejectsEverythingElse() {
        assertThat(PosterType.detect("<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(PosterType.detect("GIF89a".getBytes(StandardCharsets.US_ASCII))).isEmpty();
        assertThat(PosterType.detect(new byte[0])).isEmpty();
        assertThat(PosterType.detect(new byte[] {(byte) 0xFF})).isEmpty();     // too short to be a JPEG
        assertThat(PosterType.detect(null)).isEmpty();
    }

    @Test
    void mapsOurKeysBackToATypeAndNothingElse() {
        assertThat(PosterType.fromKey("abc.png")).contains(PosterType.PNG);
        assertThat(PosterType.fromKey("abc.exe")).isEmpty();
    }
}