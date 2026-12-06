package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.booking.TieredPricePolicy;
import com.example.cinema.hall.Seat;
import com.example.cinema.hall.SeatType;
import com.example.cinema.showtime.Showtime;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TieredPricePolicyTest {

    private static final Instant START = Instant.parse("2026-12-06T10:00:00Z");

    private final TieredPricePolicy policy = new TieredPricePolicy(new BigDecimal("4.00"));
    private final Showtime showtime = new Showtime(null, null, Instant.now(),
            Instant.now().plusSeconds(7200), new BigDecimal("12.50"));

    @Test
    void standardSeatsCostTheBasePrice() {
        assertThat(policy.priceFor(showtime, new Seat(null, "A", 1, SeatType.STANDARD)))
                .isEqualByComparingTo("12.50");
    }

    @Test
    void premiumSeatsAddTheSurcharge() {
        assertThat(policy.priceFor(showtime, new Seat(null, "E", 1, SeatType.PREMIUM)))
                .isEqualByComparingTo("16.50");
    }
}