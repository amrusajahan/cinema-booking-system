package com.example.cinema.hall;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Assumes rectangular layouts, which is all the generator produces. */
record HallLayout(int rows, int seatsPerRow, List<String> premiumRows) {

    static HallLayout of(List<Seat> seats) {
        Set<String> rowLabels = new TreeSet<>();
        Set<String> premium = new TreeSet<>();
        int maxSeatNumber = 0;
        for (Seat seat : seats) {
            rowLabels.add(seat.getRowLabel());
            maxSeatNumber = Math.max(maxSeatNumber, seat.getSeatNumber());
            if (seat.getSeatType() == SeatType.PREMIUM) {
                premium.add(seat.getRowLabel());
            }
        }
        return new HallLayout(rowLabels.size(), maxSeatNumber, List.copyOf(premium));
    }
}