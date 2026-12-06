package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.cinema.booking.*;
import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.hall.Hall;
import com.example.cinema.hall.Seat;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.hall.SeatType;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)   // enables @Mock and strict stubs
class BookingServiceTest {

    @Mock ShowtimeRepository showtimeRepository;
    @Mock SeatRepository seatRepository;
    @Mock BookingRepository bookingRepository;
    @Mock BookingSeatRepository bookingSeatRepository;
    @Mock PricingPolicy pricingPolicy;

    BookingService service;
    Hall hall;
    Showtime showtime;

    @BeforeEach
    void setUp() {
        service = new BookingService(showtimeRepository, seatRepository,
                bookingRepository, bookingSeatRepository, pricingPolicy);
        hall = withId(new Hall("Hall 1"), 1L);
        Instant start = Instant.now().plus(1, ChronoUnit.DAYS);
        showtime = withId(new Showtime(null, hall, start, start.plus(3, ChronoUnit.HOURS),
                new BigDecimal("12.50")), 100L);
    }

    @Test
    void unknownShowtime_isNotFound() {
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> service.createBooking(cmd(List.of(1L))))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void showtimeThatAlreadyStarted_isRejected() {
        Instant pastStart = Instant.now().minusSeconds(60);
        Instant started = Instant.now().minusSeconds(60);
        Showtime past = withId(new Showtime(null, hall, started, started.plusSeconds(7200),
                new BigDecimal("12.50")), 100L);
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.of(past));

        assertThatThrownBy(() -> service.createBooking(cmd(List.of(1L))))
                .isInstanceOf(InvalidBookingException.class)
                .hasMessageContaining("already started");
    }

    @Test
    void emptyOrNullSeatList_isRejected() {
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.of(showtime));

        assertThatThrownBy(() -> service.createBooking(cmd(List.of())))
                .isInstanceOf(InvalidBookingException.class);
        assertThatThrownBy(() -> service.createBooking(cmd(null)))
                .isInstanceOf(InvalidBookingException.class);
    }

    @Test
    void duplicateSeatIds_areRejected() {
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.of(showtime));

        assertThatThrownBy(() -> service.createBooking(cmd(List.of(1L, 1L))))
                .isInstanceOf(InvalidBookingException.class)
                .hasMessageContaining("Duplicate");
    }

    @Test
    void nonexistentSeat_isRejected() {
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.of(showtime));
        when(seatRepository.findAllById(any())).thenReturn(List.of(seat(1L, hall)));   // asked for 2, found 1

        assertThatThrownBy(() -> service.createBooking(cmd(List.of(1L, 2L))))
                .isInstanceOf(InvalidBookingException.class)
                .hasMessageContaining("do not exist");
    }

    @Test
    void seatFromAnotherHall_isRejected() {
        Hall otherHall = withId(new Hall("Hall 2"), 2L);
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.of(showtime));
        when(seatRepository.findAllById(any())).thenReturn(List.of(seat(1L, otherHall)));

        assertThatThrownBy(() -> service.createBooking(cmd(List.of(1L))))
                .isInstanceOf(InvalidBookingException.class)
                .hasMessageContaining("not in this showtime's hall");
    }

    @Test
    void alreadyTakenSeats_throwConflictAndSaveNothing() {
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.of(showtime));
        when(seatRepository.findAllById(any())).thenReturn(List.of(seat(1L, hall), seat(2L, hall)));
        when(bookingSeatRepository.findBookedSeatIdsAmong(eq(100L), any())).thenReturn(List.of(2L));

        assertThatThrownBy(() -> service.createBooking(cmd(List.of(1L, 2L))))
                .isInstanceOfSatisfying(SeatUnavailableException.class,
                        ex -> assertThat(ex.getSeatIds()).containsExactly(2L));

        verify(bookingRepository, never()).saveAndFlush(any());   // all-or-nothing
    }

    @Test
    void uniqueConstraintViolation_isTranslatedToConflict() {
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.of(showtime));
        when(seatRepository.findAllById(any())).thenReturn(List.of(seat(1L, hall)));
        when(bookingSeatRepository.findBookedSeatIdsAmong(eq(100L), any())).thenReturn(List.of());
        when(pricingPolicy.priceFor(any(), any())).thenReturn(new BigDecimal("12.50"));
        when(bookingRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("uq_showtime_seat"));

        assertThatThrownBy(() -> service.createBooking(cmd(List.of(1L))))
                .isInstanceOf(SeatUnavailableException.class);
    }

    @Test
    void happyPath_locksShowtimeAndTotalsTheSeatPrices() {
        when(showtimeRepository.findByIdForUpdate(100L)).thenReturn(java.util.Optional.of(showtime));
        when(seatRepository.findAllById(any())).thenReturn(List.of(seat(1L, hall), seat(2L, hall)));
        when(bookingSeatRepository.findBookedSeatIdsAmong(eq(100L), any())).thenReturn(List.of());
        when(pricingPolicy.priceFor(any(), any())).thenReturn(new BigDecimal("12.50"));

        BookingResponse response = service.createBooking(cmd(List.of(1L, 2L)));

        assertThat(response.totalAmount()).isEqualByComparingTo("25.00");
        assertThat(response.status()).isEqualTo(BookingStatus.CONFIRMED);
        assertThat(response.seats()).hasSize(2);

        ArgumentCaptor<Booking> saved = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getCustomerName()).isEqualTo("Ana");
        verify(showtimeRepository, never()).findById(any());   // we must use the LOCKING query
    }

    // ---- helpers ----
    private Showtime showtime(Hall h, Instant startsAt, BigDecimal basePrice) {
        return new Showtime(null, h, startsAt, startsAt.plus(Duration.ofHours(2)), basePrice);
    }

    private CreateBookingCommand cmd(List<Long> seatIds) {
        return new CreateBookingCommand(100L, "Ana", "ana@example.com", seatIds);
    }

    private Seat seat(long id, Hall h) {
        return withId(new Seat(h, "A", (int) id, SeatType.STANDARD), id);
    }

    private static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }
}