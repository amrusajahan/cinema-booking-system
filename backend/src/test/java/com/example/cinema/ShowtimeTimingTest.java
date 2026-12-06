package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.movie.Movie;
import com.example.cinema.showtime.ShowtimeTiming;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ShowtimeTimingTest {

    @Test
    void hallIsBlockedForFilmLengthPlusCleaningBuffer() {
        ShowtimeTiming timing = new ShowtimeTiming(15);
        Instant start = Instant.parse("2030-01-01T10:00:00Z");

        Instant end = timing.endsAt(start, new Movie("Test", null, 120));

        assertThat(end).isEqualTo(Instant.parse("2030-01-01T12:15:00Z"));
    }
}