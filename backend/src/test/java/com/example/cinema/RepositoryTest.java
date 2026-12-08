package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.cinema.booking.Booking;
import com.example.cinema.booking.BookingRepository;
import com.example.cinema.booking.BookingSeat;
import com.example.cinema.booking.BookingSeatRepository;
import com.example.cinema.hall.Seat;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
class RepositoryTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16");

    @Autowired SeatRepository seatRepository;
    @Autowired ShowtimeRepository showtimeRepository;
    @Autowired BookingRepository bookingRepository;
    @Autowired BookingSeatRepository bookingSeatRepository;
    @Autowired EntityManagerFactory emf;

    @Test
    void hallHasThirtySeatsInRowOrder() {
        Showtime showtime = showtimeRepository.findAll().get(0);
        Long hallId = showtimeRepository.findDetailsById(showtime.getId()).orElseThrow().getHall().getId();

        List<Seat> seats = seatRepository.findByHallIdOrderByRowLabelAscSeatNumberAsc(hallId);

        assertThat(seats).hasSize(30);
        assertThat(seats.get(0).getRowLabel()).isEqualTo("A");
        assertThat(seats.get(0).getSeatNumber()).isEqualTo(1);
        assertThat(seats.get(29).getRowLabel()).isEqualTo("E");
        assertThat(seats.get(29).getSeatNumber()).isEqualTo(6);
    }

    @Test
    void upcomingShowtimesLoadMovieEagerlyViaJoinFetch() {
        List<Showtime> upcoming = showtimeRepository.findUpcoming(Instant.now());

        assertThat(upcoming).hasSize(6);
        // Proves join fetch worked: the lazy association is already initialized
        assertThat(emf.getPersistenceUnitUtil().isLoaded(upcoming.get(0), "movie")).isTrue();
        assertThat(emf.getPersistenceUnitUtil().isLoaded(upcoming.get(0), "hall")).isTrue();
    }

    @Test
    void bookedSeatIdsReflectOnlyThatShowtime() {
        List<Showtime> showtimes = showtimeRepository.findAll();
        Showtime first = showtimes.get(0);
        Showtime second = showtimes.get(1);
        List<Seat> seats = seatRepository.findAll();

        saveBooking(first, "Ana", seats.get(0), seats.get(1));

        List<Long> bookedFirst = bookingSeatRepository.findBookedSeatIds(first.getId());
        List<Long> bookedSecond = bookingSeatRepository.findBookedSeatIds(second.getId());

        assertThat(bookedFirst).containsExactlyInAnyOrder(seats.get(0).getId(), seats.get(1).getId());
        assertThat(bookedSecond).isEmpty();   // same seats are still free for another showing

        List<Long> among = bookingSeatRepository.findBookedSeatIdsAmong(
                first.getId(), List.of(seats.get(1).getId(), seats.get(2).getId()));
        assertThat(among).containsExactly(seats.get(1).getId());
    }

    @Test
    void databaseRejectsDoubleBookingOfSameSeat() {
        Showtime showtime = showtimeRepository.findAll().get(0);
        Seat seat = seatRepository.findAll().get(0);

        saveBooking(showtime, "Ana", seat);

        assertThatThrownBy(() -> saveBooking(showtime, "Ben", seat))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void lockQueryReturnsShowtimeInsideTransaction() {
        Showtime showtime = showtimeRepository.findAll().get(0);

        assertThat(showtimeRepository.findByIdForUpdate(showtime.getId())).isPresent();
        assertThat(showtimeRepository.findByIdForUpdate(-1L)).isEmpty();
    }

    // --- helper ---
    private Booking saveBooking(Showtime showtime, String name, Seat... seats) {
        Booking booking = new Booking(showtime, name, name.toLowerCase() + "@example.com");
        for (Seat seat : seats) {
            booking.addSeat(new BookingSeat(booking, showtime, seat, showtime.getBasePrice()));
        }
        Booking saved = bookingRepository.save(booking);   // cascade saves the seat lines
        bookingRepository.flush();                          // run the INSERTs now
        return saved;
    }

    @Test
    void releasedSeatsAreFreeAgain_butTheDatabaseStillBlocksTwoActiveHolds() {
        Showtime showtime = showtimeRepository.findAll().get(0);
        Seat seat = seatRepository.findAll().get(0);

        Booking first = saveBooking(showtime, "Ana", seat);
        first.cancel(Instant.now());
        bookingRepository.flush();
        assertThat(bookingSeatRepository.findBookedSeatIds(showtime.getId())).isEmpty();

        saveBooking(showtime, "Ben", seat);   // allowed: the first hold was released
        assertThatThrownBy(() -> saveBooking(showtime, "Cy", seat))   // not allowed: Ben's hold is active
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}