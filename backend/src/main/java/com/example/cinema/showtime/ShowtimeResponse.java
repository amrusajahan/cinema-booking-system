package com.example.cinema.showtime;

import java.math.BigDecimal;
import java.time.Instant;

public record ShowtimeResponse(
        Long id,
        Long movieId,
        String movieTitle,
        int durationMinutes,
        Long hallId,
        String hallName,
        Instant startsAt,
        BigDecimal basePrice) {

    /** Expects movie and hall to be loaded (our findUpcoming uses join fetch). */
    public static ShowtimeResponse from(Showtime s) {
        return new ShowtimeResponse(
                s.getId(),
                s.getMovie().getId(),
                s.getMovie().getTitle(),
                s.getMovie().getDurationMinutes(),
                s.getHall().getId(),
                s.getHall().getName(),
                s.getStartsAt(),
                s.getBasePrice());
    }
}