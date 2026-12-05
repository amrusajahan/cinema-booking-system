package com.example.cinema.booking;

import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.hall.Seat;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Qualifier;

@Service   // business-logic bean; Spring creates one shared instance
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final ShowtimeRepository showtimeRepository;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final PricingPolicy pricingPolicy;

    // Constructor injection: dependencies are explicit, final, and easy to mock in tests.
    // With a single constructor, Spring needs no @Autowired.
    public BookingService(ShowtimeRepository showtimeRepository,
                          SeatRepository seatRepository,
                          BookingRepository bookingRepository,
                          BookingSeatRepository bookingSeatRepository,
                          @Qualifier("tieredPricePolicy") PricingPolicy pricingPolicy) {
        this.showtimeRepository = showtimeRepository;
        this.seatRepository = seatRepository;
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.pricingPolicy = pricingPolicy;
    }

    @Transactional
    public BookingResponse createBooking(CreateBookingCommand cmd) {

        // 1. LOCK FIRST. Concurrent bookings for this showtime wait here until we commit/rollback.
        Showtime showtime = showtimeRepository.findByIdForUpdate(cmd.showtimeId())
                .orElseThrow(() -> new ResourceNotFoundException("Showtime", cmd.showtimeId()));

        if (!showtime.getStartsAt().isAfter(Instant.now())) {
            throw new InvalidBookingException("This showtime has already started");
        }

        // 2. Validate the request against our data.
        List<Long> requestedIds = cmd.seatIds();
        if (requestedIds == null || requestedIds.isEmpty()) {
            throw new InvalidBookingException("Select at least one seat");
        }
        Set<Long> uniqueIds = new LinkedHashSet<>(requestedIds);
        if (uniqueIds.size() != requestedIds.size()) {
            throw new InvalidBookingException("Duplicate seats in request");
        }

        List<Seat> seats = seatRepository.findAllById(uniqueIds);
        if (seats.size() != uniqueIds.size()) {
            throw new InvalidBookingException("One or more seats do not exist");
        }
        Long hallId = showtime.getHall().getId();
        boolean allInThisHall = seats.stream().allMatch(s -> s.getHall().getId().equals(hallId));
        if (!allInThisHall) {
            throw new InvalidBookingException("One or more seats are not in this showtime's hall");
        }

        // 3. CHECK availability. Safe now: we hold the lock, and READ COMMITTED shows us
        //    everything committed by earlier bookings.
        List<Long> alreadyTaken = bookingSeatRepository.findBookedSeatIdsAmong(showtime.getId(), uniqueIds);
        if (!alreadyTaken.isEmpty()) {
            throw new SeatUnavailableException(alreadyTaken);
        }

        // 4. ACT: build the aggregate and save it (cascade inserts the seat lines).
        Booking booking = new Booking(showtime, cmd.customerName(), cmd.customerEmail());
        for (Seat seat : seats) {
            booking.addSeat(new BookingSeat(booking, showtime, seat, pricingPolicy.priceFor(showtime, seat)));
        }

        try {
            // saveAndFlush runs the INSERTs now, so a constraint violation surfaces HERE,
            // where we can translate it, rather than at commit time.
            bookingRepository.saveAndFlush(booking);
        } catch (DataIntegrityViolationException e) {
            // Should be unreachable while the lock works. If we ever land here, the unique
            // constraint just saved us from a double booking (e.g. a bug, or a script that
            // wrote to the table without taking the lock).
            log.warn("Unique constraint caught a double booking for showtime {} seats {}",
                    showtime.getId(), uniqueIds, e);
            throw new SeatUnavailableException(List.copyOf(uniqueIds));
        }

        return BookingResponse.from(booking);
    }

    @Transactional(readOnly = true)
    public BookingResponse getBooking(Long id) {
        Booking booking = bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking", id));
        return BookingResponse.from(booking);   // lazy associations load inside this transaction
    }
}