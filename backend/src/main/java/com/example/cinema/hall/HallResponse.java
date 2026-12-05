package com.example.cinema.hall;

import java.util.List;

public record HallResponse(
        Long id,
        String name,
        int rows,
        int seatsPerRow,
        int seatCount,
        List<String> premiumRows,
        boolean hasShowtimes) {   // the UI uses this to lock the layout inputs and the delete button
}