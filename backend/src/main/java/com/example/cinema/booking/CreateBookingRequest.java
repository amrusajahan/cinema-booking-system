package com.example.cinema.booking;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CreateBookingRequest(

        @NotNull(message = "showtimeId is required")
        Long showtimeId,

        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String customerName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email is not valid")
        @Size(max = 255, message = "Email must be at most 255 characters")
        String customerEmail,

        @NotEmpty(message = "Select at least one seat")
        @Size(max = 10, message = "You can book at most 10 seats at once")
        List<@NotNull Long> seatIds) {

    public CreateBookingCommand toCommand() {
        return new CreateBookingCommand(showtimeId, customerName.trim(), customerEmail.trim(), seatIds);
    }
}