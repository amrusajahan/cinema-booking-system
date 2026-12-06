package com.example.cinema.showtime;

import com.example.cinema.hall.Hall;
import com.example.cinema.movie.Movie;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "showtimes")
public class Showtime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "movie_id", nullable = false)
    private Movie movie;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hall_id", nullable = false)
    private Hall hall;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    protected Showtime() { }

    @Column(name = "ends_at", nullable = false)
    private Instant endsAt;

    public Showtime(Movie movie, Hall hall, Instant startsAt, Instant endsAt, BigDecimal basePrice) {
        this.movie = movie;
        this.hall = hall;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.basePrice = basePrice;
    }

    public void reschedule(Movie movie, Hall hall, Instant startsAt, Instant endsAt, BigDecimal basePrice) {
        this.movie = movie;
        this.hall = hall;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.basePrice = basePrice;
    }

    public Instant getEndsAt() { return endsAt; }

    public Long getId() { return id; }
    public Movie getMovie() { return movie; }
    public Hall getHall() { return hall; }
    public Instant getStartsAt() { return startsAt; }
    public BigDecimal getBasePrice() { return basePrice; }
}