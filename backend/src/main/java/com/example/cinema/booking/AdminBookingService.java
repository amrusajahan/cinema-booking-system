package com.example.cinema.booking;

import com.example.cinema.common.BadRequestException;
import com.example.cinema.common.ConflictException;
import com.example.cinema.common.PageResponse;
import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminBookingService {

    // Whitelist: the client names a sort KEY; we decide which entity property it maps to.
    private static final List<String> SORTABLE = List.of("createdAt", "totalAmount", "customerName");
    private static final int MAX_PAGE_SIZE = 100;

    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final ShowtimeRepository showtimeRepository;

    public AdminBookingService(BookingRepository bookingRepository, BookingSeatRepository bookingSeatRepository,
                               ShowtimeRepository showtimeRepository) {
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.showtimeRepository = showtimeRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminBookingResponse> search(BookingSearch s) {
        if (!SORTABLE.contains(s.sortBy())) {
            throw new BadRequestException("sortBy must be one of " + SORTABLE);
        }
        boolean asc = "asc".equalsIgnoreCase(s.dir());
        if (!asc && !"desc".equalsIgnoreCase(s.dir())) {
            throw new BadRequestException("dir must be 'asc' or 'desc'");
        }
        if (s.page() < 0 || s.size() < 1 || s.size() > MAX_PAGE_SIZE) {
            throw new BadRequestException("page must be 0 or more and size between 1 and " + MAX_PAGE_SIZE);
        }

        Specification<Booking> spec = BookingSpecs.fetchShowtimeDetails();
        if (s.status() != null)     spec = spec.and(BookingSpecs.hasStatus(s.status()));
        if (s.showtimeId() != null) spec = spec.and(BookingSpecs.forShowtime(s.showtimeId()));
        if (s.from() != null)       spec = spec.and(BookingSpecs.createdAtOrAfter(s.from()));
        if (s.to() != null)         spec = spec.and(BookingSpecs.createdBefore(s.to()));
        if (s.q() != null && !s.q().isBlank()) spec = spec.and(BookingSpecs.matchesText(s.q()));

        Sort.Direction direction = asc ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort.Order primary = new Sort.Order(direction, s.sortBy());
        if (s.sortBy().equals("customerName")) {
            primary = primary.ignoreCase();                    // "ana" sorts next to "Ana"
        }
        // "id" is the tiebreaker that keeps page boundaries stable when the primary key ties.
        Sort sort = Sort.by(primary, new Sort.Order(direction, "id"));

        Page<Booking> page = bookingRepository.findAll(spec, PageRequest.of(s.page(), s.size(), sort));

        // Query 2: all seat lines for just this page, in one go (no N+1).
        List<Long> ids = page.getContent().stream().map(Booking::getId).toList();
        Map<Long, List<BookingSeat>> linesByBooking = ids.isEmpty() ? Map.of()
                : bookingSeatRepository.findLinesWithSeats(ids).stream()
                .collect(Collectors.groupingBy(l -> l.getBooking().getId()));

        Instant now = Instant.now();
        return PageResponse.of(page.map(b ->
                AdminBookingResponse.from(b, linesByBooking.getOrDefault(b.getId(), List.of()), now)));
    }

    @Transactional
    public AdminBookingResponse cancel(Long bookingId) {
        // Lock the showtime FIRST (the same lock customers and showtime edits take), THEN load the booking.
        // Order matters: loading the booking before the lock could hand us a stale copy if another admin
        // cancels it while we wait. Asking only for the showtime ID keeps the entity out of the cache.
        Long showtimeId = bookingRepository.findShowtimeIdByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));
        Showtime showtime = showtimeRepository.findByIdForUpdate(showtimeId)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime", showtimeId));
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", bookingId));

        Instant now = Instant.now();
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new ConflictException("BOOKING_ALREADY_CANCELLED", "This booking was already cancelled.");
        }
        if (!showtime.getStartsAt().isAfter(now)) {
            throw new ConflictException("BOOKING_NOT_CANCELLABLE",
                    "This showtime has already started, so the booking can't be cancelled.");
        }

        booking.cancel(now);   // dirty checking writes the UPDATEs at commit; the lock is released then too
        return AdminBookingResponse.from(booking, booking.getSeats(), now);
    }
}