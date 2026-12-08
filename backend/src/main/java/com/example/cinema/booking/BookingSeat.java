package com.example.cinema.booking;

import com.example.cinema.hall.Seat;
import com.example.cinema.showtime.Showtime;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "booking_seats")
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    // Duplicated from booking on purpose: lets the DB enforce UNIQUE(showtime_id, seat_id)
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "showtime_id", nullable = false)
    private Showtime showtime;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    protected BookingSeat() { }

    public BookingSeat(Booking booking, Showtime showtime, Seat seat, BigDecimal price) {
        this.booking = booking;
        this.showtime = showtime;
        this.seat = seat;
        this.price = price;
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public Showtime getShowtime() { return showtime; }
    public Seat getSeat() { return seat; }
    public BigDecimal getPrice() { return price; }

    @Column(name = "released_at")
    private Instant releasedAt;

    public void release(Instant when) { this.releasedAt = when; }
    public boolean isReleased() { return releasedAt != null; }
    public Instant getReleasedAt() { return releasedAt; }
}