package com.example.cinema.dashboard;

import com.example.cinema.booking.AdminBookingResponse;
import com.example.cinema.showtime.AdminShowtimeResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record DashboardResponse(
        Instant generatedAt,
        String zone,
        int days,
        Summary summary,
        List<DayRevenue> daily,                      // exactly `days` entries, oldest first, gaps filled with zeros
        List<AdminShowtimeResponse> upcoming,        // next shows, with occupancy
        List<TopMovie> topMovies,
        List<AdminBookingResponse> recentBookings) {

    public record Summary(
            BigDecimal revenueToday,
            BigDecimal revenueInRange,
            long ticketsToday,
            long ticketsInRange,
            long bookingsInRange,
            long cancelledInRange,
            int upcomingShowtimes,                   // starting in the next 7 days
            int upcomingFillPercent) { }

    public record DayRevenue(LocalDate date, BigDecimal revenue, long bookings, long tickets) { }

    public record TopMovie(Long movieId, String title, long tickets, BigDecimal revenue) { }
}