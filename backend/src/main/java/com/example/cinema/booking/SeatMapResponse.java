package com.example.cinema.booking;

import com.example.cinema.hall.SeatType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record SeatMapResponse(
        Long showtimeId,
        String movieTitle,
        String hallName,
        Instant startsAt,
        List<SeatStatus> seats) {

    public record SeatStatus(
            Long id,
            String rowLabel,
            int seatNumber,
            SeatType type,
            BigDecimal price,
            boolean booked) { }
}