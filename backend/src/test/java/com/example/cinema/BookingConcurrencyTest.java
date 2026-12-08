package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.booking.BookingRepository;
import com.example.cinema.booking.BookingSeatRepository;
import com.example.cinema.booking.BookingService;
import com.example.cinema.booking.CreateBookingCommand;
import com.example.cinema.booking.SeatUnavailableException;
import com.example.cinema.hall.Seat;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import com.example.cinema.booking.AdminBookingService;
import com.example.cinema.booking.BookingResponse;

@SpringBootTest
@Testcontainers
class BookingConcurrencyTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Autowired BookingService bookingService;
    @Autowired ShowtimeRepository showtimeRepository;
    @Autowired SeatRepository seatRepository;
    @Autowired BookingRepository bookingRepository;
    @Autowired BookingSeatRepository bookingSeatRepository;
    @Autowired AdminBookingService adminBookingService;

    Long showtimeId;
    List<Long> seatIds;

    @BeforeEach
    void setUp() {
        Showtime showtime = showtimeRepository.findUpcoming(java.time.Instant.now()).get(0);
        showtimeId = showtime.getId();
        List<Seat> seats = seatRepository
                .findByHallIdOrderByRowLabelAscSeatNumberAsc(showtime.getHall().getId());
        seatIds = seats.stream().map(Seat::getId).toList();
    }

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAll();   // real commits happened, so we clean up ourselves
    }

    @Test
    void tenUsersFightForTheSameSeat_exactlyOneWins() throws Exception {
        Long contestedSeat = seatIds.get(0);

        List<Boolean> results = runConcurrently(10, i -> () -> {
            bookingService.createBooking(new CreateBookingCommand(
                    showtimeId, "User" + i, "user" + i + "@example.com", List.of(contestedSeat)));
            return true;
        });

        assertThat(results.stream().filter(r -> r).count()).isEqualTo(1);
        assertThat(results.stream().filter(r -> !r).count()).isEqualTo(9);
        assertThat(bookingSeatRepository.findBookedSeatIds(showtimeId)).containsExactly(contestedSeat);
    }

    @Test
    void overlappingMultiSeatBookings_isAllOrNothing() throws Exception {
        // Both want seat index 2. A: {0,1,2}  B: {2,3,4}
        List<Long> a = List.of(seatIds.get(0), seatIds.get(1), seatIds.get(2));
        List<Long> b = List.of(seatIds.get(2), seatIds.get(3), seatIds.get(4));

        List<Boolean> results = runConcurrently(2, i -> () -> {
            bookingService.createBooking(new CreateBookingCommand(
                    showtimeId, "User" + i, "user" + i + "@example.com", i == 0 ? a : b));
            return true;
        });

        assertThat(results.stream().filter(r -> r).count()).isEqualTo(1);
        // The loser must leave NOTHING behind: exactly 3 seats booked, not 5 or 4.
        assertThat(bookingSeatRepository.findBookedSeatIds(showtimeId)).hasSize(3);
    }

    @Test
    void differentSeatsForSameShow_bothSucceed() throws Exception {
        List<Boolean> results = runConcurrently(2, i -> () -> {
            bookingService.createBooking(new CreateBookingCommand(
                    showtimeId, "User" + i, "user" + i + "@example.com", List.of(seatIds.get(i))));
            return true;
        });

        assertThat(results).containsOnly(true);
        assertThat(bookingSeatRepository.findBookedSeatIds(showtimeId)).hasSize(2);
    }

    @Test
    void afterACancellation_tenUsersFightForTheReleasedSeat_exactlyOneWins() throws Exception {
        Long seat = seatIds.get(0);
        BookingResponse original = bookingService.createBooking(
                new CreateBookingCommand(showtimeId, "Original", "orig@example.com", List.of(seat)));
        adminBookingService.cancel(original.id());
        assertThat(bookingSeatRepository.findBookedSeatIds(showtimeId)).isEmpty();

        List<Boolean> results = runConcurrently(10, i -> () -> {
            bookingService.createBooking(new CreateBookingCommand(
                    showtimeId, "User" + i, "user" + i + "@example.com", List.of(seat)));
            return true;
        });

        assertThat(results.stream().filter(r -> r).count()).isEqualTo(1);
        assertThat(bookingSeatRepository.findBookedSeatIds(showtimeId)).containsExactly(seat);
    }

    /**
     * Starts n threads, releases them at the same instant, and returns for each:
     * true = booking succeeded, false = lost with SeatUnavailableException.
     * Any other exception fails the test.
     */
    private List<Boolean> runConcurrently(int n, java.util.function.IntFunction<Supplier<Boolean>> taskFactory)
            throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(n);
        CountDownLatch ready = new CountDownLatch(n);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Boolean>> futures = new ArrayList<>();

        for (int i = 0; i < n; i++) {
            Supplier<Boolean> task = taskFactory.apply(i);
            futures.add(pool.submit(() -> {
                ready.countDown();
                go.await();                       // everyone waits for the starting gun
                try {
                    return task.get();
                } catch (SeatUnavailableException e) {
                    return false;
                }
            }));
        }

        ready.await();
        go.countDown();                           // fire!

        List<Boolean> results = new ArrayList<>();
        for (Future<Boolean> f : futures) {
            results.add(f.get(15, TimeUnit.SECONDS));   // rethrows unexpected exceptions
        }
        pool.shutdown();
        return results;
    }
}