package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.booking.AdminBookingService;
import com.example.cinema.booking.BookingRepository;
import com.example.cinema.booking.BookingResponse;
import com.example.cinema.booking.BookingService;
import com.example.cinema.booking.CreateBookingCommand;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import tools.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.admin.username=bookadmin",
        "app.admin.password=Booking-pass-123"
})
@Testcontainers
class AdminBookingIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @LocalServerPort int port;
    @Autowired BookingService bookingService;
    @Autowired AdminBookingService adminBookingService;
    @Autowired BookingRepository bookingRepository;
    @Autowired ShowtimeRepository showtimeRepository;
    @Autowired SeatRepository seatRepository;

    RestClient client;
    String token;
    Long showtimeId;
    List<Long> seatIds;

    @BeforeEach
    void setUp() {
        client = RestClient.builder().baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> { }).build();
        token = call(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", "bookadmin", "password", "Booking-pass-123")).getBody().get("token").asText();

        Showtime showtime = showtimeRepository.findUpcoming(Instant.now()).get(0);
        showtimeId = showtime.getId();
        seatIds = seatRepository.findByHallIdOrderByRowLabelAscSeatNumberAsc(showtime.getHall().getId())
                .stream().map(s -> s.getId()).toList();
    }

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAll();
    }

    @Test
    void adminEndpointsRequireAToken() {
        assertThat(get("/api/admin/bookings", null).getStatusCode().value()).isEqualTo(401);
        assertThat(call(HttpMethod.POST, "/api/admin/bookings/1/cancel", null, null).getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void pagination_splitsTheResultsAndReportsTotals_newestFirst() {
        for (int i = 0; i < 25; i++) {
            book(String.format("Pager %02d", i), i);
        }

        JsonNode firstPage = get("/api/admin/bookings?q=Pager&size=10", token).getBody();
        assertThat(firstPage.get("totalItems").asInt()).isEqualTo(25);
        assertThat(firstPage.get("totalPages").asInt()).isEqualTo(3);
        assertThat(firstPage.get("items").size()).isEqualTo(10);
        assertThat(firstPage.get("items").get(0).get("customerName").asText()).isEqualTo("Pager 24");   // newest first

        JsonNode lastPage = get("/api/admin/bookings?q=Pager&size=10&page=2", token).getBody();
        assertThat(lastPage.get("items").size()).isEqualTo(5);
        assertThat(lastPage.get("items").get(0).get("seats").size()).isEqualTo(1);   // seat lines were attached
    }

    @Test
    void textSearch_matchesNameOrEmail_andTreatsWildcardsLiterally() {
        BookingResponse ana = book("Ana Perera", 0);
        book("Ben Silva", 1);

        assertThat(names(get("/api/admin/bookings?q=perera", token))).containsExactly("Ana Perera");
        assertThat(names(get("/api/admin/bookings?q={q}", token, "ben.silva@"))).containsExactly("Ben Silva");
        assertThat(names(get("/api/admin/bookings?q={q}", token, "#" + ana.id()))).containsExactly("Ana Perera");
        assertThat(get("/api/admin/bookings?q={q}", token, "%").getBody().get("totalItems").asInt()).isZero();
    }

    @Test
    void statusAndShowtimeFilters() {
        BookingResponse ana = book("Ana", 0);
        book("Ben", 1);
        adminBookingService.cancel(ana.id());

        assertThat(names(get("/api/admin/bookings?status=CANCELLED", token))).containsExactly("Ana");
        assertThat(names(get("/api/admin/bookings?status=CONFIRMED", token))).containsExactly("Ben");
        assertThat(get("/api/admin/bookings?showtimeId=" + showtimeId, token).getBody().get("totalItems").asInt()).isEqualTo(2);
        assertThat(get("/api/admin/bookings?showtimeId=999999", token).getBody().get("totalItems").asInt()).isZero();
    }

    @Test
    void dateRange_isHalfOpen() {
        book("Ana", 0);
        String anHourAgo = Instant.now().minus(1, ChronoUnit.HOURS).toString();
        String inAnHour = Instant.now().plus(1, ChronoUnit.HOURS).toString();

        assertThat(get("/api/admin/bookings?from={f}&to={t}", token, anHourAgo, inAnHour).getBody().get("totalItems").asInt()).isEqualTo(1);
        assertThat(get("/api/admin/bookings?from={f}", token, inAnHour).getBody().get("totalItems").asInt()).isZero();
        assertThat(get("/api/admin/bookings?to={t}", token, anHourAgo).getBody().get("totalItems").asInt()).isZero();
    }

    @Test
    void sorting_isWhitelisted_andPageSizeIsCapped() {
        book("Cara", 0);
        book("abel", 1);
        book("Bo", 2);

        assertThat(names(get("/api/admin/bookings?sortBy=customerName&dir=asc", token)))
                .containsExactly("abel", "Bo", "Cara");   // case-insensitive

        ResponseEntity<JsonNode> badSort = get("/api/admin/bookings?sortBy=customerEmail", token);
        assertThat(badSort.getStatusCode().value()).isEqualTo(400);
        assertThat(get("/api/admin/bookings?size=1000", token).getStatusCode().value()).isEqualTo(400);
        assertThat(get("/api/admin/bookings?page=-1", token).getStatusCode().value()).isEqualTo(400);
        assertThat(get("/api/admin/bookings?status=NOPE", token).getBody().get("code").asText()).isEqualTo("MALFORMED_REQUEST");
    }

    @Test
    void cancelling_releasesTheSeats_keepsHistory_andAllowsRebooking() {
        BookingResponse ana = book("Ana", 0);
        long seatId = seatIds.get(0);
        assertThat(seatBooked(seatId)).isTrue();

        ResponseEntity<JsonNode> cancelled = call(HttpMethod.POST, "/api/admin/bookings/" + ana.id() + "/cancel", token, null);
        assertThat(cancelled.getStatusCode().value()).isEqualTo(200);
        assertThat(cancelled.getBody().get("status").asText()).isEqualTo("CANCELLED");
        assertThat(cancelled.getBody().get("cancellable").asBoolean()).isFalse();
        assertThat(cancelled.getBody().get("seats").get(0).get("released").asBoolean()).isTrue();
        assertThat(seatBooked(seatId)).isFalse();   // free again on the PUBLIC seat map

        ResponseEntity<JsonNode> again = call(HttpMethod.POST, "/api/admin/bookings/" + ana.id() + "/cancel", token, null);
        assertThat(again.getStatusCode().value()).isEqualTo(409);
        assertThat(again.getBody().get("code").asText()).isEqualTo("BOOKING_ALREADY_CANCELLED");

        ResponseEntity<JsonNode> rebook = call(HttpMethod.POST, "/api/bookings", null, Map.of("showtimeId", showtimeId,
                "customerName", "Ben", "customerEmail", "ben@example.com", "seatIds", List.of(seatId)));
        assertThat(rebook.getStatusCode().value()).isEqualTo(201);
        assertThat(get("/api/admin/bookings", token).getBody().get("totalItems").asInt()).isEqualTo(2);   // history kept
    }

    @Test
    void cancellingAnUnknownBooking_returns404() {
        assertThat(call(HttpMethod.POST, "/api/admin/bookings/999999/cancel", token, null).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void cancelledSeats_noLongerCountTowardShowtimeOccupancy() {
        BookingResponse ana = book("Ana", 0);
        adminBookingService.cancel(ana.id());

        JsonNode showtimes = get("/api/admin/showtimes", token).getBody();
        JsonNode ours = StreamSupport.stream(showtimes.spliterator(), false)
                .filter(s -> s.get("id").asLong() == showtimeId).findFirst().orElseThrow();
        assertThat(ours.get("bookedSeats").asInt()).isZero();
    }

    // ---- helpers ----
    private BookingResponse book(String name, int seatIndex) {
        return bookingService.createBooking(new CreateBookingCommand(showtimeId, name,
                name.toLowerCase().replace(' ', '.') + "@example.com", List.of(seatIds.get(seatIndex))));
    }

    private boolean seatBooked(long seatId) {
        JsonNode seats = get("/api/showtimes/" + showtimeId + "/seats", null).getBody().get("seats");
        return StreamSupport.stream(seats.spliterator(), false)
                .filter(s -> s.get("id").asLong() == seatId).findFirst().orElseThrow().get("booked").asBoolean();
    }

    private static List<String> names(ResponseEntity<JsonNode> response) {
        List<String> names = new ArrayList<>();
        response.getBody().get("items").forEach(i -> names.add(i.get("customerName").asText()));
        return names;
    }

    // Query values go through URI variables so "%" and ":" are encoded correctly.
    private ResponseEntity<JsonNode> get(String template, String bearer, Object... vars) {
        return client.get().uri(template, vars)
                .headers(h -> { if (bearer != null) h.setBearerAuth(bearer); })
                .retrieve().toEntity(JsonNode.class);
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