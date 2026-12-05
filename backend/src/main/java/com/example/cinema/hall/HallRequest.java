package com.example.cinema.hall;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record HallRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @NotNull(message = "Rows is required")
        @Min(value = 1, message = "At least 1 row")
        @Max(value = 26, message = "At most 26 rows (A-Z)")
        Integer rows,

        @NotNull(message = "Seats per row is required")
        @Min(value = 1, message = "At least 1 seat per row")
        @Max(value = 20, message = "At most 20 seats per row")
        Integer seatsPerRow,

        @Size(max = 26, message = "Too many premium rows")
        List<@NotBlank @Size(max = 1) String> premiumRows) {
}