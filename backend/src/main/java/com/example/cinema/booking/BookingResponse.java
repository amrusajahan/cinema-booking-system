package com.example.cinema.booking;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record BookingResponse(
        Long id,
        Long showtimeId,
        String customerName,
        String customerEmail,
        BookingStatus status,
        BigDecimal totalAmount,
        Instant createdAt,
        List<BookedSeat> seats) {

    public record BookedSeat(Long seatId, String rowLabel, int seatNumber, BigDecimal price) { }

    /** Call inside a transaction: it touches lazy associations. */
    public static BookingResponse from(Booking b) {
        List<BookedSeat> seats = b.getSeats().stream()
                .map(line -> new BookedSeat(
                        line.getSeat().getId(),
                        line.getSeat().getRowLabel(),
                        line.getSeat().getSeatNumber(),
                        line.getPrice()))
                .toList();
        return new BookingResponse(
                b.getId(), b.getShowtime().getId(), b.getCustomerName(), b.getCustomerEmail(),
                b.getStatus(), b.getTotalAmount(), b.getCreatedAt(), seats);
    }
}