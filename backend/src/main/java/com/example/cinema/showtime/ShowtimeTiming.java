package com.example.cinema.showtime;

import com.example.cinema.movie.Movie;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ShowtimeTiming {

    private final Duration cleaningBuffer;

    public ShowtimeTiming(@Value("${app.scheduling.cleaning-buffer-minutes:15}") long bufferMinutes) {
        this.cleaningBuffer = Duration.ofMinutes(bufferMinutes);
    }

    /** When the hall becomes free again: film length plus cleaning time. */
    public Instant endsAt(Instant startsAt, Movie movie) {
        return startsAt.plus(Duration.ofMinutes(movie.getDurationMinutes())).plus(cleaningBuffer);
    }
}