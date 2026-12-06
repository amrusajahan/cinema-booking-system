package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.cinema.booking.BookingRepository;
import com.example.cinema.hall.Hall;
import com.example.cinema.hall.HallRepository;
import com.example.cinema.movie.Movie;
import com.example.cinema.movie.MovieRepository;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import tools.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.admin.username=showadmin",
        "app.admin.password=Showtime-pass-123"
})
@Testcontainers
class AdminShowtimeIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @LocalServerPort int port;
    @Autowired BookingRepository bookingRepository;
    @Autowired ShowtimeRepository showtimeRepository;
    @Autowired MovieRepository movieRepository;
    @Autowired HallRepository hallRepository;

    RestClient client;
    String token;
    long movieId;
    int movieMinutes;
    long hallId;
    Instant base;                                   // far in the future, so it never meets seed data
    final List<Long> created = new ArrayList<>();   // showtimes to remove afterwards

    @BeforeEach
    void setUp() {
        client = RestClient.builder().baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> { }).build();
        token = call(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", "showadmin", "password", "Showtime-pass-123")).getBody().get("token").asText();

        JsonNode movie = call(HttpMethod.GET, "/api/admin/movies", token, null).getBody().get(0);
        movieId = movie.get("id").asLong();
        movieMinutes = movie.get("durationMinutes").asInt();
        hallId = StreamSupport.stream(call(HttpMethod.GET, "/api/admin/halls", token, null).getBody().spliterator(), false)
                .filter(h -> h.get("name").asText().equals("Hall 1")).findFirst().orElseThrow().get("id").asLong();
        base = Instant.now().plus(60, ChronoUnit.DAYS).truncatedTo(ChronoUnit.DAYS).plus(10, ChronoUnit.HOURS);
    }

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAll();
        showtimeRepository.deleteAllById(created);
    }

    @Test
    void endTimeIsFilmLengthPlusTheCleaningBuffer() {
        ResponseEntity<JsonNode> response = schedule(base);

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(Instant.parse(response.getBody().get("endsAt").asText()))
                .isEqualTo(base.plus(movieMinutes + 15, ChronoUnit.MINUTES));
    }

    @Test
    void overlapIsRejected_butBackToBackIsAllowed() {
        ResponseEntity<JsonNode> first = schedule(base);
        Instant freeAt = Instant.parse(first.getBody().get("endsAt").asText());

        ResponseEntity<JsonNode> clash = schedule(base.plus(30, ChronoUnit.MINUTES));
        assertThat(clash.getStatusCode().value()).isEqualTo(409);
        assertThat(clash.getBody().get("code").asText()).isEqualTo("SHOWTIME_OVERLAP");

        assertThat(schedule(freeAt.minusSeconds(60)).getStatusCode().value()).isEqualTo(409);
        assertThat(schedule(freeAt).getStatusCode().value()).isEqualTo(201);   // exactly when the hall frees up
    }

    @Test
    void pastStartTime_returns400WithAFieldError() {
        ResponseEntity<JsonNode> response = schedule(Instant.now().minus(1, ChronoUnit.HOURS));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().get("fieldErrors").has("startsAt")).isTrue();
    }

    @Test
    void unknownMovie_returns400() {
        ResponseEntity<JsonNode> response = call(HttpMethod.POST, "/api/admin/showtimes", token,
                Map.of("movieId", 999_999, "hallId", hallId, "startsAt", base.toString(), "basePrice", 10));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void showtimeWithBookings_cannotBeMovedOrDeleted_butPriceCanChange() {
        long id = schedule(base).getBody().get("id").asLong();
        long seatId = call(HttpMethod.GET, "/api/showtimes/" + id + "/seats", null, null)
                .getBody().get("seats").get(0).get("id").asLong();
        assertThat(call(HttpMethod.POST, "/api/bookings", null, Map.of("showtimeId", id,
                "customerName", "Ana", "customerEmail", "ana@example.com", "seatIds", List.of(seatId)))
                .getStatusCode().value()).isEqualTo(201);

        ResponseEntity<JsonNode> move = update(id, base.plus(3, ChronoUnit.HOURS), 12.50);
        assertThat(move.getStatusCode().value()).isEqualTo(409);
        assertThat(move.getBody().get("code").asText()).isEqualTo("SHOWTIME_HAS_BOOKINGS");

        ResponseEntity<JsonNode> repriced = update(id, base, 15.00);
        assertThat(repriced.getStatusCode().value()).isEqualTo(200);
        assertThat(repriced.getBody().get("bookedSeats").asInt()).isEqualTo(1);

        ResponseEntity<JsonNode> delete = call(HttpMethod.DELETE, "/api/admin/showtimes/" + id, token, null);
        assertThat(delete.getStatusCode().value()).isEqualTo(409);
    }

    @Test
    void unbookedShowtime_canBeMovedAndDeleted() {
        long id = schedule(base).getBody().get("id").asLong();

        ResponseEntity<JsonNode> moved = update(id, base.plus(5, ChronoUnit.HOURS), 12.50);
        assertThat(moved.getStatusCode().value()).isEqualTo(200);
        assertThat(Instant.parse(moved.getBody().get("startsAt").asText())).isEqualTo(base.plus(5, ChronoUnit.HOURS));

        assertThat(call(HttpMethod.DELETE, "/api/admin/showtimes/" + id, token, null).getStatusCode().value()).isEqualTo(204);
    }

    @Test
    void aShowtimeDoesNotConflictWithItself() {
        long id = schedule(base).getBody().get("id").asLong();

        // Re-saving the same slot must not be reported as an overlap with itself.
        assertThat(update(id, base, 11.00).getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void theDatabaseItselfRejectsOverlap_evenIfTheServiceIsBypassed() {
        schedule(base);
        Movie movie = movieRepository.findById(movieId).orElseThrow();
        Hall hall = hallRepository.findById(hallId).orElseThrow();
        Instant clashStart = base.plus(30, ChronoUnit.MINUTES);

        assertThatThrownBy(() -> showtimeRepository.saveAndFlush(
                new Showtime(movie, hall, clashStart, clashStart.plus(2, ChronoUnit.HOURS), new java.math.BigDecimal("10.00"))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void fourAdminsSchedulingTheSameSlot_exactlyOneWins() throws Exception {
        int threads = 4;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                ready.countDown();
                go.await();
                return schedule(base).getStatusCode().value();
            }));
        }
        ready.await();
        go.countDown();

        List<Integer> statuses = new ArrayList<>();
        for (Future<Integer> f : results) {
            statuses.add(f.get(20, TimeUnit.SECONDS));
        }
        pool.shutdown();

        assertThat(statuses.stream().filter(s -> s == 201).count()).isEqualTo(1);
        assertThat(statuses.stream().filter(s -> s == 409).count()).isEqualTo(threads - 1);
    }

    // ---- helpers ----
    private ResponseEntity<JsonNode> schedule(Instant start) {
        ResponseEntity<JsonNode> response = call(HttpMethod.POST, "/api/admin/showtimes", token,
                Map.of("movieId", movieId, "hallId", hallId, "startsAt", start.toString(), "basePrice", 12.50));
        if (response.getStatusCode().value() == 201) {
            synchronized (created) {
                created.add(response.getBody().get("id").asLong());
            }
        }
        return response;
    }

    private ResponseEntity<JsonNode> update(long id, Instant start, double price) {
        return call(HttpMethod.PUT, "/api/admin/showtimes/" + id, token,
                Map.of("movieId", movieId, "hallId", hallId, "startsAt", start.toString(), "basePrice", price));
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String path, String bearer, Object body) {
        RestClient.RequestBodySpec spec = client.method(method).uri(path)
                .headers(h -> { if (bearer != null) h.setBearerAuth(bearer); });
        if (body != null) {
            spec.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return spec.retrieve().toEntity(JsonNode.class);
    }
}