package com.example.cinema.showtime;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;

public record ShowtimeRequest(
        @NotNull(message = "Movie is required") Long movieId,
        @NotNull(message = "Hall is required") Long hallId,

        @NotNull(message = "Start time is required")
        @Future(message = "Start time must be in the future")
        Instant startsAt,

        @NotNull(message = "Price is required")
        @DecimalMin(value = "0.00", message = "Price can't be negative")
        @Digits(integer = 8, fraction = 2, message = "Price can have at most 2 decimals")
        BigDecimal basePrice) {
}