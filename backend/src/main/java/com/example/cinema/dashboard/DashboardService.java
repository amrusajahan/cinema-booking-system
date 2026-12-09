package com.example.cinema.dashboard;

import com.example.cinema.booking.AdminBookingResponse;
import com.example.cinema.booking.AdminBookingService;
import com.example.cinema.booking.BookingRepository;
import com.example.cinema.booking.BookingSearch;
import com.example.cinema.booking.BookingSeatRepository;
import com.example.cinema.booking.BookingStatus;
import com.example.cinema.common.BadRequestException;
import com.example.cinema.dashboard.DashboardResponse.DayRevenue;
import com.example.cinema.dashboard.DashboardResponse.Summary;
import com.example.cinema.dashboard.DashboardResponse.TopMovie;
import com.example.cinema.showtime.AdminShowtimeResponse;
import com.example.cinema.showtime.AdminShowtimeService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private static final Set<Integer> RANGES = Set.of(7, 14, 30, 90);   // allow-list: bounds the work per request
    private static final int UPCOMING_DAYS = 7;
    private static final int UPCOMING_LIST_SIZE = 6;
    private static final int TOP_MOVIES = 5;
    private static final int RECENT_BOOKINGS = 5;

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final AdminShowtimeService adminShowtimeService;
    private final AdminBookingService adminBookingService;

    public DashboardService(BookingRepository bookingRepository, BookingSeatRepository bookingSeatRepository,
                            AdminShowtimeService adminShowtimeService, AdminBookingService adminBookingService) {
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.adminShowtimeService = adminShowtimeService;
        this.adminBookingService = adminBookingService;
    }

    // One read-only transaction: all the queries below see a consistent snapshot of the data.
    @Transactional(readOnly = true)
    public DashboardResponse get(String zone, int days) {
        ZoneId zoneId = parseZone(zone);
        if (!RANGES.contains(days)) {
            throw new BadRequestException("days must be one of " + new TreeSet<>(RANGES));
        }

        Instant now = Instant.now();
        LocalDate today = now.atZone(zoneId).toLocalDate();
        LocalDate firstDay = today.minusDays(days - 1L);
        // The range is [start of first day, start of the day after today) in the ADMIN's zone.
        Instant from = firstDay.atStartOfDay(zoneId).toInstant();
        Instant to = today.plusDays(1).atStartOfDay(zoneId).toInstant();

        List<DayRevenue> daily = dailySeries(zoneId, firstDay, days, from, to);

        // ---- derived totals (summing ~14 numbers in Java is fine; the heavy lifting was in SQL) ----
        DayRevenue todayRow = daily.get(daily.size() - 1);
        BigDecimal revenueInRange = daily.stream().map(DayRevenue::revenue).reduce(BigDecimal.ZERO, BigDecimal::add);
        long ticketsInRange = daily.stream().mapToLong(DayRevenue::tickets).sum();
        long bookingsInRange = daily.stream().mapToLong(DayRevenue::bookings).sum();
        long cancelled = bookingRepository.countCancelledBetween(BookingStatus.CANCELLED, from, to);

        List<AdminShowtimeResponse> upcoming =
                adminShowtimeService.listStartingBetween(now, now.plus(UPCOMING_DAYS, ChronoUnit.DAYS));
        long bookedSeats = upcoming.stream().mapToLong(AdminShowtimeResponse::bookedSeats).sum();
        long capacity = upcoming.stream().mapToLong(AdminShowtimeResponse::totalSeats).sum();
        int fillPercent = capacity == 0 ? 0 : (int) Math.round(bookedSeats * 100.0 / capacity);

        List<TopMovie> topMovies = bookingSeatRepository
                .topMovies(BookingStatus.CONFIRMED, from, to, PageRequest.of(0, TOP_MOVIES)).stream()
                .map(m -> new TopMovie(m.getMovieId(), m.getTitle(), m.getTickets(), m.getRevenue()))
                .toList();

        // Reuse Step 11's search: newest first, no filters.
        List<AdminBookingResponse> recent = adminBookingService
                .search(new BookingSearch(null, null, null, null, null, "createdAt", "desc", 0, RECENT_BOOKINGS))
                .items();

        Summary summary = new Summary(todayRow.revenue(), revenueInRange, todayRow.tickets(), ticketsInRange,
                bookingsInRange, cancelled, upcoming.size(), fillPercent);

        return new DashboardResponse(now, zoneId.getId(), days, summary, daily,
                upcoming.stream().limit(UPCOMING_LIST_SIZE).toList(), topMovies, recent);
    }

    /** One entry per calendar day in the range, even days with no sales. */
    private List<DayRevenue> dailySeries(ZoneId zone, LocalDate firstDay, int days, Instant from, Instant to) {
        Map<LocalDate, BookingRepository.DailySales> sales = bookingRepository
                .dailySales(zone.getId(), from, to).stream()
                .collect(Collectors.toMap(r -> LocalDate.parse(r.getDay()), Function.identity()));

        return IntStream.range(0, days)
                .mapToObj(i -> firstDay.plusDays(i))
                .map(day -> {
                    BookingRepository.DailySales row = sales.get(day);
                    return row == null
                            ? new DayRevenue(day, BigDecimal.ZERO, 0, 0)
                            : new DayRevenue(day, row.getRevenue(), row.getBookings(), row.getTickets());
                })
                .toList();
    }

    // Only a real IANA region ID reaches the SQL. Java also accepts forms like "UTC+5" that Postgres wouldn't.
    private static ZoneId parseZone(String zone) {
        if (zone == null || !ZoneId.getAvailableZoneIds().contains(zone)) {
            throw new BadRequestException("zone must be an IANA time zone such as Asia/Colombo");
        }
        return ZoneId.of(zone);
    }
}