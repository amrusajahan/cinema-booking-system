package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.booking.BookingRepository;
import tools.jackson.databind.JsonNode;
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
        "app.admin.username=catalogadmin",
        "app.admin.password=Catalog-pass-123"
})
@Testcontainers
class AdminCatalogIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @LocalServerPort int port;
    @Autowired BookingRepository bookingRepository;

    RestClient client;
    String token;

    @BeforeEach
    void setUp() {
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> { })   // never throw on 4xx
                .build();
        token = call(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", "catalogadmin", "password", "Catalog-pass-123"))
                .getBody().get("token").asText();
    }

    @AfterEach
    void cleanUp() {
        bookingRepository.deleteAll();
    }

    @Test
    void adminEndpointsRequireAToken() {
        assertThat(call(HttpMethod.GET, "/api/admin/movies", null, null).getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void movieLifecycle_createUpdateDelete() {
        ResponseEntity<JsonNode> created = call(HttpMethod.POST, "/api/admin/movies", token,
                Map.of("title", "Dune", "description", "Sand.", "durationMinutes", 155));
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        long id = created.getBody().get("id").asLong();

        ResponseEntity<JsonNode> updated = call(HttpMethod.PUT, "/api/admin/movies/" + id, token,
                Map.of("title", "Dune: Part One", "description", "Sand.", "durationMinutes", 155));
        assertThat(updated.getBody().get("title").asText()).isEqualTo("Dune: Part One");

        assertThat(call(HttpMethod.DELETE, "/api/admin/movies/" + id, token, null).getStatusCode().value()).isEqualTo(204);
        assertThat(call(HttpMethod.DELETE, "/api/admin/movies/" + id, token, null).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void invalidMovie_returns400WithFieldErrors() {
        ResponseEntity<JsonNode> response = call(HttpMethod.POST, "/api/admin/movies", token,
                Map.of("title", "", "durationMinutes", 0));

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(response.getBody().get("code").asText()).isEqualTo("VALIDATION_FAILED");
        assertThat(response.getBody().get("fieldErrors").has("title")).isTrue();
        assertThat(response.getBody().get("fieldErrors").has("durationMinutes")).isTrue();
    }

    @Test
    void movieWithShowtimes_cannotBeDeleted() {
        JsonNode movies = call(HttpMethod.GET, "/api/admin/movies", token, null).getBody();
        long seededMovieId = movies.get(0).get("id").asLong();   // seed data has showtimes for both movies

        ResponseEntity<JsonNode> response = call(HttpMethod.DELETE, "/api/admin/movies/" + seededMovieId, token, null);

        assertThat(response.getStatusCode().value()).isEqualTo(409);
        assertThat(response.getBody().get("code").asText()).isEqualTo("MOVIE_IN_USE");
    }

    @Test
    void createHall_generatesTheSeatLayout() {
        ResponseEntity<JsonNode> response = call(HttpMethod.POST, "/api/admin/halls", token,
                Map.of("name", "Gen " + System.nanoTime(), "rows", 3, "seatsPerRow", 4, "premiumRows", List.of("C")));

        assertThat(response.getStatusCode().value()).isEqualTo(201);
        assertThat(response.getBody().get("seatCount").asInt()).isEqualTo(12);
        assertThat(response.getBody().get("premiumRows").get(0).asText()).isEqualTo("C");
        assertThat(response.getBody().get("hasShowtimes").asBoolean()).isFalse();
    }

    @Test
    void unusedHall_canBeResizedAndDeleted() {
        String name = "Temp " + System.nanoTime();
        long id = call(HttpMethod.POST, "/api/admin/halls", token,
                Map.of("name", name, "rows", 2, "seatsPerRow", 2)).getBody().get("id").asLong();

        ResponseEntity<JsonNode> resized = call(HttpMethod.PUT, "/api/admin/halls/" + id, token,
                Map.of("name", name, "rows", 3, "seatsPerRow", 5));
        assertThat(resized.getStatusCode().value()).isEqualTo(200);
        assertThat(resized.getBody().get("seatCount").asInt()).isEqualTo(15);

        assertThat(call(HttpMethod.DELETE, "/api/admin/halls/" + id, token, null).getStatusCode().value()).isEqualTo(204);
    }

    @Test
    void duplicateHallName_returns409() {
        String name = "Dup " + System.nanoTime();
        call(HttpMethod.POST, "/api/admin/halls", token, Map.of("name", name, "rows", 1, "seatsPerRow", 1));

        ResponseEntity<JsonNode> second = call(HttpMethod.POST, "/api/admin/halls", token,
                Map.of("name", name.toUpperCase(), "rows", 1, "seatsPerRow", 1));

        assertThat(second.getStatusCode().value()).isEqualTo(409);
        assertThat(second.getBody().get("code").asText()).isEqualTo("DUPLICATE_NAME");
    }

    @Test
    void hallWithShowtimes_layoutIsLocked_butPremiumRowsCanChange_andItCannotBeDeleted() {
        long hallId = seededHallId();

        ResponseEntity<JsonNode> resize = call(HttpMethod.PUT, "/api/admin/halls/" + hallId, token,
                Map.of("name", "Hall 1", "rows", 6, "seatsPerRow", 6));
        assertThat(resize.getStatusCode().value()).isEqualTo(409);
        assertThat(resize.getBody().get("code").asText()).isEqualTo("LAYOUT_LOCKED");

        ResponseEntity<JsonNode> premium = call(HttpMethod.PUT, "/api/admin/halls/" + hallId, token,
                Map.of("name", "Hall 1", "rows", 5, "seatsPerRow", 6, "premiumRows", List.of("E")));
        assertThat(premium.getStatusCode().value()).isEqualTo(200);
        assertThat(premium.getBody().get("premiumRows").get(0).asText()).isEqualTo("E");

        ResponseEntity<JsonNode> delete = call(HttpMethod.DELETE, "/api/admin/halls/" + hallId, token, null);
        assertThat(delete.getStatusCode().value()).isEqualTo(409);
        assertThat(delete.getBody().get("code").asText()).isEqualTo("HALL_IN_USE");
    }

    @Test
    void premiumSeat_costsMoreOnTheSeatMap_andInTheBooking() {
        call(HttpMethod.PUT, "/api/admin/halls/" + seededHallId(), token,
                Map.of("name", "Hall 1", "rows", 5, "seatsPerRow", 6, "premiumRows", List.of("E")));

        long showtimeId = call(HttpMethod.GET, "/api/showtimes", null, null).getBody().get(0).get("id").asLong();
        JsonNode seatMap = call(HttpMethod.GET, "/api/showtimes/" + showtimeId + "/seats", null, null).getBody();

        JsonNode premiumSeat = findSeat(seatMap, "E", 1);
        JsonNode standardSeat = findSeat(seatMap, "A", 1);
        assertThat(premiumSeat.get("type").asText()).isEqualTo("PREMIUM");
        assertThat(premiumSeat.get("price").decimalValue()).isEqualByComparingTo("16.50");
        assertThat(standardSeat.get("price").decimalValue()).isEqualByComparingTo("12.50");

        ResponseEntity<JsonNode> booking = call(HttpMethod.POST, "/api/bookings", null, Map.of(
                "showtimeId", showtimeId, "customerName", "Ana", "customerEmail", "ana@example.com",
                "seatIds", List.of(premiumSeat.get("id").asLong())));
        assertThat(booking.getStatusCode().value()).isEqualTo(201);
        assertThat(booking.getBody().get("totalAmount").decimalValue()).isEqualByComparingTo("16.50");
    }

    // ---- helpers ----
    private long seededHallId() {
        JsonNode halls = call(HttpMethod.GET, "/api/admin/halls", token, null).getBody();
        return StreamSupport.stream(halls.spliterator(), false)
                .filter(h -> h.get("name").asText().equals("Hall 1"))
                .findFirst().orElseThrow().get("id").asLong();
    }

    private static JsonNode findSeat(JsonNode seatMap, String row, int number) {
        return StreamSupport.stream(seatMap.get("seats").spliterator(), false)
                .filter(s -> s.get("rowLabel").asText().equals(row) && s.get("seatNumber").asInt() == number)
                .findFirst().orElseThrow();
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