package com.example.cinema.booking;

import java.time.Instant;

public record BookingSearch(BookingStatus status, Long showtimeId, Instant from, Instant to, String q,
                            String sortBy, String dir, int page, int size) { }