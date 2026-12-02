package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.booking.BookingRepository;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class BookingApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    @LocalServerPort int port;
    @Autowired ShowtimeRepository showtimeRepository;
    @Autowired SeatRepository seatRepository;
    @Autowired BookingRepository bookingRepository;

    RestClient client;
    Long showtimeId;
    Long seatId;

    @BeforeEach
    void setUp() {
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> { })   // don't throw on 4xx/5xx
                .build();
        Showtime showtime = showtimeRepository.findUpcoming(Instant.now()).get(0);
        showtimeId = showtime.getId();
        seatId = seatRepository.findByHallIdOrderByRowLabelAscSeatNumberAsc(showtime.getHall().getId())
                .get(0).getId();
    }

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAll();
    }

    @Test
    void bookThenRebook_returns201Then409WithTheContractTheUiExpects() {
        ResponseEntity<Map<String, Object>> first = postBooking(bookingBody("Ana", List.of(seatId)));
        assertThat(first.getStatusCode().value()).isEqualTo(201);
        assertThat(first.getHeaders().getLocation()).isNotNull();
        assertThat(first.getBody()).containsEntry("status", "CONFIRMED");

        ResponseEntity<Map<String, Object>> second = postBooking(bookingBody("Ben", List.of(seatId)));
        assertThat(second.getStatusCode().value()).isEqualTo(409);
        assertThat(second.getBody())
                .containsEntry("code", "SEAT_UNAVAILABLE")
                .containsEntry("status", 409);
        assertThat((List<?>) second.getBody().get("seatIds")).hasSize(1);
    }

    @Test
    void seatMapShowsTheSeatAsBookedAfterwards() {
        postBooking(bookingBody("Ana", List.of(seatId)));

        Map<String, Object> seatMap = client.get().uri("/api/showtimes/{id}/seats", showtimeId)
                .retrieve().body(JSON_OBJECT);

        List<?> seats = (List<?>) seatMap.get("seats");
        assertThat(seats).hasSize(30);
        long booked = seats.stream()
                .map(s -> (Map<?, ?>) s)
                .filter(s -> Boolean.TRUE.equals(s.get("booked")))
                .count();
        assertThat(booked).isEqualTo(1);
    }

    @Test
    void invalidRequest_returns400WithFieldErrors() {
        ResponseEntity<Map<String, Object>> response = postBooking(
                Map.of("showtimeId", showtimeId, "customerName", "", "customerEmail", "nope", "seatIds", List.of()));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody()).containsEntry("code", "VALIDATION_FAILED");
        assertThat((Map<String, ?>) response.getBody().get("fieldErrors")).containsKeys("customerName", "customerEmail", "seatIds");
    }

    @Test
    void unknownShowtime_returns404() {
        ResponseEntity<Map<String, Object>> response = postBooking(Map.of(
                "showtimeId", 999_999, "customerName", "Ana", "customerEmail", "ana@example.com", "seatIds", List.of(seatId)));

        assertThat(response.getStatusCode().value()).isEqualTo(404);
        assertThat(response.getBody()).containsEntry("code", "NOT_FOUND");
    }

    // ---- helpers ----
    private Map<String, Object> bookingBody(String name, List<Long> seatIds) {
        return Map.of("showtimeId", showtimeId, "customerName", name,
                "customerEmail", name.toLowerCase() + "@example.com", "seatIds", seatIds);
    }

    private ResponseEntity<Map<String, Object>> postBooking(Map<String, Object> body) {
        return client.post().uri("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON).body(body)
                .retrieve().toEntity(JSON_OBJECT);
    }
}