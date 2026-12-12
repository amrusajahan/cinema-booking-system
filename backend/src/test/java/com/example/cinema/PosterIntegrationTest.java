package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.cinema.movie.MovieRepository;
import tools.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.admin.username=posteradmin",
        "app.admin.password=Poster-pass-123"
})
@Testcontainers
class
PosterIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @TempDir
    static Path postersDir;   // uploaded files go to a throwaway folder, never to ./data

    @DynamicPropertySource
    static void storage(DynamicPropertyRegistry registry) {
        registry.add("app.storage.posters-dir", () -> postersDir.toString());
    }

    static final byte[] PNG = Base64.getDecoder()
            .decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mNkYPhfDwAChwGA60e6kgAAAABJRU5ErkJggg==");

    @LocalServerPort int port;
    @Autowired MovieRepository movieRepository;

    RestClient client;
    String token;
    final List<Long> createdMovies = new ArrayList<>();

    @BeforeEach
    void setUp() {
        client = RestClient.builder().baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> { }).build();
        token = json(HttpMethod.POST, "/api/auth/login", null,
                Map.of("username", "posteradmin", "password", "Poster-pass-123")).getBody().get("token").asText();
    }

    @AfterEach
    void cleanUp() {
        movieRepository.deleteAllById(createdMovies);
    }

    @Test
    void uploadedPosterIsServedPubliclyWithImmutableCaching() {
        long id = newMovie();

        ResponseEntity<JsonNode> uploaded = upload(id, "my-holiday.png", PNG, token);
        assertThat(uploaded.getStatusCode().value()).isEqualTo(200);
        String url = uploaded.getBody().get("posterUrl").asText();
        assertThat(url).matches("/api/posters/[0-9a-f-]{36}\\.png").doesNotContain("holiday");

        ResponseEntity<byte[]> image = client.get().uri(url).retrieve().toEntity(byte[].class);   // no token
        assertThat(image.getStatusCode().value()).isEqualTo(200);
        assertThat(image.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(image.getHeaders().getCacheControl()).contains("immutable");
        assertThat(image.getBody()).isEqualTo(PNG);
    }

    @Test
    void publicShowtimesCarryThePosterUrl() {
        JsonNode first = json(HttpMethod.GET, "/api/showtimes", null, null).getBody().get(0);
        long movieId = first.get("movieId").asLong();
        String url = upload(movieId, "p.png", PNG, token).getBody().get("posterUrl").asText();
        try {
            JsonNode showtimes = json(HttpMethod.GET, "/api/showtimes", null, null).getBody();
            assertThat(StreamSupport.stream(showtimes.spliterator(), false)
                    .filter(s -> s.get("movieId").asLong() == movieId)
                    .allMatch(s -> url.equals(s.get("posterUrl").asText()))).isTrue();
        } finally {
            json(HttpMethod.DELETE, "/api/admin/movies/" + movieId + "/poster", token, null);
        }
    }

    @Test
    void aFileThatIsNotAnImageIsRejected_whateverItIsCalled() throws IOException {
        long id = newMovie();
        long before = fileCount();

        ResponseEntity<JsonNode> response = upload(id, "cute-cat.png", "<script>alert(1)</script>".getBytes(), token);

        assertThat(response.getStatusCode().value()).isEqualTo(400);
        assertThat(fileCount()).isEqualTo(before);
    }

    @Test
    void replacingAPosterDeletesTheOldFile() {
        long id = newMovie();
        String first = upload(id, "a.png", PNG, token).getBody().get("posterUrl").asText();
        String second = upload(id, "b.png", PNG, token).getBody().get("posterUrl").asText();

        assertThat(second).isNotEqualTo(first);
        assertThat(status(first)).isEqualTo(404);
        assertThat(status(second)).isEqualTo(200);
    }

    @Test
    void removingAPosterClearsTheUrlAndDeletesTheFile() {
        long id = newMovie();
        String url = upload(id, "a.png", PNG, token).getBody().get("posterUrl").asText();

        ResponseEntity<JsonNode> removed = json(HttpMethod.DELETE, "/api/admin/movies/" + id + "/poster", token, null);

        assertThat(removed.getStatusCode().value()).isEqualTo(200);
        assertThat(removed.getBody().get("posterUrl").isNull()).isTrue();
        assertThat(status(url)).isEqualTo(404);
    }

    @Test
    void deletingTheMovieDeletesItsPoster() {
        long id = newMovie();
        String url = upload(id, "a.png", PNG, token).getBody().get("posterUrl").asText();

        assertThat(json(HttpMethod.DELETE, "/api/admin/movies/" + id, token, null).getStatusCode().value()).isEqualTo(204);

        assertThat(status(url)).isEqualTo(404);
    }

    @Test
    void uploadingToAnUnknownMovieLeavesNoOrphanFile() throws IOException {
        long before = fileCount();

        assertThat(upload(999_999, "a.png", PNG, token).getStatusCode().value()).isEqualTo(404);

        assertThat(fileCount()).isEqualTo(before);
    }

    @Test
    void editingTheMovieKeepsItsPoster() {
        long id = newMovie();
        String url = upload(id, "a.png", PNG, token).getBody().get("posterUrl").asText();

        ResponseEntity<JsonNode> edited = json(HttpMethod.PUT, "/api/admin/movies/" + id, token,
                Map.of("title", "Renamed", "description", "x", "durationMinutes", 100));

        assertThat(edited.getBody().get("posterUrl").asText()).isEqualTo(url);
    }

    @Test
    void anonymousUploadIsRefused_andUnknownKeysAre404() {
        long id = newMovie();
        assertThat(upload(id, "a.png", PNG, null).getStatusCode().value()).isEqualTo(401);
        assertThat(status("/api/posters/not-a-real-key.png")).isEqualTo(404);
    }

    // ---- helpers ----
    private long newMovie() {
        long id = json(HttpMethod.POST, "/api/admin/movies", token,
                Map.of("title", "Poster test", "durationMinutes", 90)).getBody().get("id").asLong();
        createdMovies.add(id);
        return id;
    }

    private long fileCount() throws IOException {
        try (Stream<Path> files = Files.list(postersDir)) {
            return files.count();
        }
    }

    private int status(String path) {
        return client.get().uri(path).retrieve().toBodilessEntity().getStatusCode().value();
    }

    private ResponseEntity<JsonNode> upload(long movieId, String filename, byte[] bytes, String bearer) {
        MultiValueMap<String, Object> parts = new LinkedMultiValueMap<>();
        parts.add("file", new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return filename;   // makes it a "file" part rather than a plain form field
            }
        });
        return client.put().uri("/api/admin/movies/{id}/poster", movieId)
                .headers(h -> { if (bearer != null) h.setBearerAuth(bearer); })
                .contentType(MediaType.MULTIPART_FORM_DATA).body(parts)
                .retrieve().toEntity(JsonNode.class);
    }

    private ResponseEntity<JsonNode> json(HttpMethod method, String path, String bearer, Object body) {
        RestClient.RequestBodySpec spec = client.method(method).uri(path)
                .headers(h -> { if (bearer != null) h.setBearerAuth(bearer); });
        if (body != null) {
            spec.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        return spec.retrieve().toEntity(JsonNode.class);
    }
}