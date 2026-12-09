package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.cinema.booking.AdminBookingService;
import com.example.cinema.booking.BookingRepository;
import com.example.cinema.booking.BookingResponse;
import com.example.cinema.booking.BookingService;
import com.example.cinema.booking.CreateBookingCommand;
import com.example.cinema.common.BadRequestException;
import com.example.cinema.dashboard.DashboardResponse;
import com.example.cinema.dashboard.DashboardService;
import com.example.cinema.hall.Seat;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.showtime.AdminShowtimeResponse;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers
class DashboardIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired DashboardService dashboardService;
    @Autowired BookingService bookingService;
    @Autowired AdminBookingService adminBookingService;
    @Autowired BookingRepository bookingRepository;
    @Autowired ShowtimeRepository showtimeRepository;
    @Autowired SeatRepository seatRepository;
    @Autowired JdbcTemplate jdbc;

    List<Showtime> shows;   // upcoming, earliest first, movie + hall loaded
    List<Long> seatIds;

    @BeforeEach
    void setUp() {
        shows = showtimeRepository.findUpcoming(Instant.now());
        seatIds = seatRepository.findByHallIdOrderByRowLabelAscSeatNumberAsc(shows.get(0).getHall().getId())
                .stream().map(Seat::getId).toList();
    }

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAll();
    }

    @Test
    void revenueCountsConfirmedBookingsOnly() {
        book(shows.get(0), "Ana", 0, 1);                                   // 2 seats x 12.50
        BookingResponse cancelled = book(shows.get(0), "Ben", 2);
        adminBookingService.cancel(cancelled.id());

        DashboardResponse dashboard = dashboardService.get("UTC", 7);

        assertThat(dashboard.summary().revenueToday()).isEqualByComparingTo("25.00");
        assertThat(dashboard.summary().revenueInRange()).isEqualByComparingTo("25.00");
        assertThat(dashboard.summary().ticketsToday()).isEqualTo(2);
        assertThat(dashboard.summary().bookingsInRange()).isEqualTo(1);
        assertThat(dashboard.summary().cancelledInRange()).isEqualTo(1);
    }

    @Test
    void dailySeriesHasOneEntryPerDay_includingEmptyDays() {
        book(shows.get(0), "Ana", 0);

        DashboardResponse dashboard = dashboardService.get("UTC", 7);

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        assertThat(dashboard.daily()).hasSize(7);
        assertThat(dashboard.daily().get(0).date()).isEqualTo(today.minusDays(6));
        assertThat(dashboard.daily().get(6).date()).isEqualTo(today);
        assertThat(dashboard.daily().subList(0, 6))
                .allSatisfy(day -> assertThat(day.revenue()).isEqualByComparingTo("0"));
    }

    @Test
    void theViewersTimeZoneDecidesWhichDayASaleBelongsTo() {
        BookingResponse sale = book(shows.get(0), "Ana", 0);
        LocalDate utcDay = LocalDate.now(ZoneOffset.UTC).minusDays(2);
        Instant lateEvening = utcDay.atTime(20, 0).toInstant(ZoneOffset.UTC);   // 01:30 NEXT day in Colombo (+5:30)
        jdbc.update("UPDATE bookings SET created_at = ? WHERE id = ?",
                OffsetDateTime.ofInstant(lateEvening, ZoneOffset.UTC), sale.id());

        DashboardResponse utc = dashboardService.get("UTC", 7);
        assertThat(revenueOn(utc, utcDay)).isEqualByComparingTo("12.50");
        assertThat(revenueOn(utc, utcDay.plusDays(1))).isEqualByComparingTo("0");

        DashboardResponse colombo = dashboardService.get("Asia/Colombo", 7);
        assertThat(revenueOn(colombo, utcDay)).isEqualByComparingTo("0");
        assertThat(revenueOn(colombo, utcDay.plusDays(1))).isEqualByComparingTo("12.50");
    }

    @Test
    void topMoviesAreRankedByRevenue() {
        Showtime first = shows.get(0);
        Showtime other = shows.stream()
                .filter(s -> !s.getMovie().getId().equals(first.getMovie().getId()))
                .findFirst().orElseThrow();
        book(first, "Ana", 0, 1);       // 25.00
        book(other, "Ben", 2);          // 12.50

        List<DashboardResponse.TopMovie> top = dashboardService.get("UTC", 7).topMovies();

        assertThat(top).hasSize(2);
        assertThat(top.get(0).movieId()).isEqualTo(first.getMovie().getId());
        assertThat(top.get(0).tickets()).isEqualTo(2);
        assertThat(top.get(0).revenue()).isEqualByComparingTo("25.00");
    }

    @Test
    void upcomingShowsReportTheirOccupancy() {
        Showtime show = shows.get(0);
        book(show, "Ana", 0, 1, 2);

        DashboardResponse dashboard = dashboardService.get("UTC", 7);

        AdminShowtimeResponse ours = dashboard.upcoming().stream()
                .filter(s -> s.id().equals(show.getId())).findFirst().orElseThrow();
        assertThat(ours.bookedSeats()).isEqualTo(3);
        assertThat(ours.totalSeats()).isEqualTo(30);
        assertThat(dashboard.summary().upcomingShowtimes()).isGreaterThanOrEqualTo(1);
        assertThat(dashboard.summary().upcomingFillPercent()).isBetween(1, 100);
    }

    @Test
    void recentBookingsAreNewestFirstAndCappedAtFive() {
        for (int i = 0; i < 6; i++) {
            book(shows.get(0), "Guest" + i, i);
        }

        List<?> recent = dashboardService.get("UTC", 7).recentBookings();

        assertThat(recent).hasSize(5);
        assertThat(dashboardService.get("UTC", 7).recentBookings().get(0).customerName()).isEqualTo("Guest5");
    }

    @Test
    void anEmptyTheatreProducesZerosNotNullsOrErrors() {
        DashboardResponse dashboard = dashboardService.get("UTC", 30);

        assertThat(dashboard.summary().revenueInRange()).isEqualByComparingTo("0");
        assertThat(dashboard.daily()).hasSize(30);
        assertThat(dashboard.topMovies()).isEmpty();
        assertThat(dashboard.recentBookings()).isEmpty();
    }

    @Test
    void invalidInputIsRejected() {
        assertThatThrownBy(() -> dashboardService.get("Mars/Olympus", 7)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> dashboardService.get(null, 7)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> dashboardService.get("UTC", 5)).isInstanceOf(BadRequestException.class);
    }

    // ---- helpers ----
    private BookingResponse book(Showtime show, String name, int... seatIndexes) {
        List<Long> ids = Arrays.stream(seatIndexes).mapToObj(seatIds::get).toList();
        return bookingService.createBooking(new CreateBookingCommand(
                show.getId(), name, name.toLowerCase() + "@example.com", ids));
    }

    private static BigDecimal revenueOn(DashboardResponse dashboard, LocalDate day) {
        return dashboard.daily().stream().filter(d -> d.date().equals(day)).findFirst().orElseThrow().revenue();
    }
}