package com.example.cinema.booking;

import java.util.List;

public class SeatUnavailableException extends RuntimeException {

    private final List<Long> seatIds;

    public SeatUnavailableException(List<Long> seatIds) {
        super("These seats are no longer available: " + seatIds);
        this.seatIds = List.copyOf(seatIds);
    }

    /** The UI uses these to highlight exactly which seats were lost. */
    public List<Long> getSeatIds() {
        return seatIds;
    }
}