package com.example.cinema;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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

import org.assertj.core.api.InstanceOfAssertFactories;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "app.admin.username=testadmin",
        "app.admin.password=Sup3r-secret-pass"   // AdminBootstrap creates this user at startup
})
@Testcontainers
class AuthIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() { };

    @LocalServerPort int port;
    RestClient client;

    @BeforeEach
    void setUp() {
        client = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(status -> true, (req, res) -> { })
                .build();
    }

    @Test
    void loginThenUseTheTokenOnAdminEndpoints() {
        String token = loginAndGetToken("testadmin", "Sup3r-secret-pass");

        Map<String, Object> me = get("/api/auth/me", token).getBody();
        assertThat(me).containsEntry("username", "testadmin");
        assertThat(me.get("roles"))
                .asInstanceOf(InstanceOfAssertFactories.list(String.class))
                .containsExactly("ADMIN");

        // 404 (not 401/403) proves the admin rule let us through to the controller
        assertThat(get("/api/bookings/999999", token).getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void usernameIsCaseInsensitive() {
        assertThat(loginAndGetToken("TESTADMIN", "Sup3r-secret-pass")).isNotBlank();
    }

    @Test
    void wrongPassword_returns401() {
        ResponseEntity<Map<String, Object>> response = login("testadmin", "wrong-password");

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        assertThat(response.getBody()).containsEntry("code", "INVALID_CREDENTIALS");
    }

    @Test
    void adminEndpointWithoutToken_returns401() {
        assertThat(get("/api/bookings/1", null).getStatusCode().value()).isEqualTo(401);
    }

    @Test
    void publicEndpointsWorkAnonymously_butRejectGarbageTokens() {
        assertThat(get("/api/showtimes", null).getStatusCode().value()).isEqualTo(200);
        // The gotcha: an invalid token is rejected even where no login is required.
        assertThat(get("/api/showtimes", "garbage").getStatusCode().value()).isEqualTo(401);
    }

    // ---- helpers ----
    private ResponseEntity<Map<String, Object>> login(String username, String password) {
        return client.post().uri("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("username", username, "password", password))
                .retrieve().toEntity(JSON_OBJECT);
    }

    private String loginAndGetToken(String username, String password) {
        return (String) login(username, password).getBody().get("token");
    }

    private ResponseEntity<Map<String, Object>> get(String path, String token) {
        return client.get().uri(path)
                .headers(h -> { if (token != null) h.setBearerAuth(token); })
                .retrieve().toEntity(JSON_OBJECT);
    }
}