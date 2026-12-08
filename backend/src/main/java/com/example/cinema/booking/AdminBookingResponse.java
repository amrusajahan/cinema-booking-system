package com.example.cinema.booking;

import com.example.cinema.hall.SeatType;
import com.example.cinema.showtime.Showtime;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public record AdminBookingResponse(
        Long id,
        BookingStatus status,
        String customerName,
        String customerEmail,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant cancelledAt,
        Long showtimeId,
        String movieTitle,
        String hallName,
        Instant showtimeStartsAt,
        boolean cancellable,        // the server decides; the UI only reads this
        List<Line> seats) {

    public record Line(Long seatId, String rowLabel, int seatNumber, SeatType type, BigDecimal price, boolean released) { }

    static AdminBookingResponse from(Booking b, List<BookingSeat> lines, Instant now) {
        Showtime showtime = b.getShowtime();
        List<Line> seatLines = lines.stream()
                .sorted(Comparator.comparing((BookingSeat l) -> l.getSeat().getRowLabel())
                        .thenComparingInt(l -> l.getSeat().getSeatNumber()))
                .map(l -> new Line(l.getSeat().getId(), l.getSeat().getRowLabel(), l.getSeat().getSeatNumber(),
                        l.getSeat().getSeatType(), l.getPrice(), l.isReleased()))
                .toList();
        boolean cancellable = b.getStatus() != BookingStatus.CANCELLED && showtime.getStartsAt().isAfter(now);
        return new AdminBookingResponse(
                b.getId(), b.getStatus(), b.getCustomerName(), b.getCustomerEmail(), b.getTotalAmount(),
                b.getCreatedAt(), b.getCancelledAt(), showtime.getId(), showtime.getMovie().getTitle(),
                showtime.getHall().getName(), showtime.getStartsAt(), cancellable, seatLines);
    }
}