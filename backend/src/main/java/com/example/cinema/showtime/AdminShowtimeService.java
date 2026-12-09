package com.example.cinema.showtime;

import com.example.cinema.common.BadRequestException;
import com.example.cinema.common.ConflictException;
import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.hall.Hall;
import com.example.cinema.hall.HallRepository;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.movie.Movie;
import com.example.cinema.movie.MovieRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminShowtimeService {

    private static final String OVERLAP_CONSTRAINT = "ex_showtimes_no_overlap";
    private static final long NO_ID = -1L;

    private final ShowtimeRepository showtimeRepository;
    private final MovieRepository movieRepository;
    private final HallRepository hallRepository;
    private final SeatRepository seatRepository;
    private final ShowtimeTiming timing;

    public AdminShowtimeService(ShowtimeRepository showtimeRepository, MovieRepository movieRepository,
                                HallRepository hallRepository, SeatRepository seatRepository,
                                ShowtimeTiming timing) {
        this.showtimeRepository = showtimeRepository;
        this.movieRepository = movieRepository;
        this.hallRepository = hallRepository;
        this.seatRepository = seatRepository;
        this.timing = timing;
    }

    @Transactional(readOnly = true)
    public List<AdminShowtimeResponse> list(boolean includePast) {
        return withOccupancy(showtimeRepository.findEndingAfter(includePast ? Instant.EPOCH : Instant.now()));
    }

    /** Shows that start strictly inside (from, to). Used by the dashboard. */
    @Transactional(readOnly = true)
    public List<AdminShowtimeResponse> listStartingBetween(Instant from, Instant to) {
        return withOccupancy(showtimeRepository.findStartingBetween(from, to));
    }

    private List<AdminShowtimeResponse> withOccupancy(List<Showtime> found) {
        if (found.isEmpty()) {
            return List.of();
        }
        // Two aggregate queries for the whole list (no N+1).
        Map<Long, Long> booked = showtimeRepository
                .countBookedSeats(found.stream().map(Showtime::getId).toList()).stream()
                .collect(Collectors.toMap(ShowtimeRepository.BookedSeatCount::getShowtimeId,
                        ShowtimeRepository.BookedSeatCount::getSeats));
        Map<Long, Long> totals = seatRepository
                .countByHall(found.stream().map(s -> s.getHall().getId()).distinct().toList()).stream()
                .collect(Collectors.toMap(SeatRepository.HallSeatCount::getHallId,
                        SeatRepository.HallSeatCount::getSeats));

        return found.stream()
                .map(s -> AdminShowtimeResponse.from(s,
                        booked.getOrDefault(s.getId(), 0L), totals.getOrDefault(s.getHall().getId(), 0L)))
                .toList();
    }

    @Transactional
    public AdminShowtimeResponse create(ShowtimeRequest request) {
        Movie movie = findMovie(request.movieId());
        Hall hall = findHall(request.hallId());
        Instant start = request.startsAt().truncatedTo(ChronoUnit.MINUTES);
        Instant end = timing.endsAt(start, movie);

        ensureHallFree(hall, start, end, NO_ID);
        Showtime saved = flushTranslatingOverlap(
                showtimeRepository, new Showtime(movie, hall, start, end, request.basePrice()));
        return toResponse(saved, 0);
    }

    @Transactional
    public AdminShowtimeResponse update(Long id, ShowtimeRequest request) {
        // Same row lock as BookingService: a customer can't book while we decide and apply the change.
        Showtime showtime = showtimeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime", id));

        if (!showtime.getStartsAt().isAfter(Instant.now())) {
            throw new ConflictException("SHOWTIME_STARTED", "This showtime has already started, so it can't be edited.");
        }

        Movie movie = findMovie(request.movieId());
        Hall hall = findHall(request.hallId());
        Instant start = request.startsAt().truncatedTo(ChronoUnit.MINUTES);
        Instant end = timing.endsAt(start, movie);

        long sold = showtimeRepository.countBookedSeatsFor(id);
        boolean moved = !movie.getId().equals(showtime.getMovie().getId())
                || !hall.getId().equals(showtime.getHall().getId())
                || !start.equals(showtime.getStartsAt());
        if (sold > 0 && moved) {
            throw new ConflictException("SHOWTIME_HAS_BOOKINGS",
                    sold + (sold == 1 ? " seat is" : " seats are") + " already booked, so the movie, hall and start time "
                            + "can't change. You can still change the price for future bookings.");
        }

        ensureHallFree(hall, start, end, id);
        showtime.reschedule(movie, hall, start, end, request.basePrice());
        return toResponse(flushTranslatingOverlap(showtimeRepository, showtime), sold);
    }

    @Transactional
    public void delete(Long id) {
        Showtime showtime = showtimeRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime", id));
        if (showtimeRepository.countBookings(id) > 0) {
            throw new ConflictException("SHOWTIME_HAS_BOOKINGS",
                    "This showtime has bookings, so it can't be deleted.");
        }
        showtimeRepository.delete(showtime);
    }

    // ---- helpers ----

    private void ensureHallFree(Hall hall, Instant start, Instant end, long excludeId) {
        List<Showtime> clashes = showtimeRepository.findOverlapping(hall.getId(), start, end, excludeId);
        if (clashes.isEmpty()) {
            return;
        }
        String extra = clashes.size() > 1 ? " (and " + (clashes.size() - 1) + " more)" : "";
        throw new ConflictException("SHOWTIME_OVERLAP", "“" + clashes.get(0).getMovie().getTitle() + "”" + extra
                + " already occupies " + hall.getName() + " at that time. The hall is blocked for the film "
                + "plus a cleaning break.");
    }

    /** saveAndFlush runs the SQL now, so the exclusion constraint fires HERE where we can translate it. */
    private static Showtime flushTranslatingOverlap(ShowtimeRepository repo, Showtime showtime) {
        try {
            return repo.saveAndFlush(showtime);
        } catch (DataIntegrityViolationException e) {
            String cause = e.getMostSpecificCause().getMessage();
            if (cause != null && cause.contains(OVERLAP_CONSTRAINT)) {
                // Two admins raced past the check above; the database caught it.
                throw new ConflictException("SHOWTIME_OVERLAP",
                        "That time slot was just taken in this hall. Refresh and pick another time.");
            }
            throw e;   // some other constraint: let the global handler deal with it
        }
    }

    private Movie findMovie(Long id) {
        return movieRepository.findById(id).orElseThrow(() -> new BadRequestException("The selected movie doesn't exist"));
    }

    private Hall findHall(Long id) {
        return hallRepository.findById(id).orElseThrow(() -> new BadRequestException("The selected hall doesn't exist"));
    }

    private AdminShowtimeResponse toResponse(Showtime showtime, long bookedSeats) {
        long total = seatRepository.countByHallId(showtime.getHall().getId());
        return AdminShowtimeResponse.from(showtime, bookedSeats, total);
    }
}