package com.example.cinema.showtime;

import java.math.BigDecimal;
import java.time.Instant;

public record AdminShowtimeResponse(
        Long id,
        Long movieId,
        String movieTitle,
        int durationMinutes,
        Long hallId,
        String hallName,
        Instant startsAt,
        Instant endsAt,          // when the hall is free again (includes the cleaning buffer)
        BigDecimal basePrice,
        long bookedSeats,
        long totalSeats) {

    public static AdminShowtimeResponse from(Showtime s, long bookedSeats, long totalSeats) {
        return new AdminShowtimeResponse(
                s.getId(), s.getMovie().getId(), s.getMovie().getTitle(), s.getMovie().getDurationMinutes(),
                s.getHall().getId(), s.getHall().getName(), s.getStartsAt(), s.getEndsAt(),
                s.getBasePrice(), bookedSeats, totalSeats);
    }
}