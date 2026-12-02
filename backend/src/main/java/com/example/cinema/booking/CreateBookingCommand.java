package com.example.cinema.booking;

import java.util.List;

public record CreateBookingCommand(
        Long showtimeId,
        String customerName,
        String customerEmail,
        List<Long> seatIds) {
}