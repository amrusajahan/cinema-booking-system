package com.example.cinema;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;

import com.example.cinema.auth.*;
import com.example.cinema.booking.*;
import com.example.cinema.common.CorsConfig;
import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.showtime.ShowtimeService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import com.example.cinema.movie.AdminMovieService;
import com.example.cinema.hall.AdminHallService;
import com.example.cinema.common.ConflictException;
import com.example.cinema.showtime.AdminShowtimeService;
import com.example.cinema.booking.AdminBookingService;
import com.example.cinema.dashboard.DashboardService;
import com.example.cinema.common.BadRequestException;
import com.example.cinema.movie.PosterService;
import com.example.cinema.movie.PosterStorage;
import com.example.cinema.movie.MovieResponse;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

@WebMvcTest   // web layer only: controllers + advice + CORS config. No DB, no real services.
@Import({SecurityConfig.class, CorsConfig.class})   // load OUR rules, not Spring's lock-everything default
class ApiContractTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean BookingService bookingService;
    @MockitoBean SeatMapService seatMapService;
    @MockitoBean ShowtimeService showtimeService;
    @MockitoBean AuthService authService;      // AuthController is now part of the web layer
    @MockitoBean JwtDecoder jwtDecoder;        // required by the resource-server config; unused here
    @MockitoBean AdminMovieService adminMovieService;
    @MockitoBean AdminHallService adminHallService;
    @MockitoBean AdminShowtimeService adminShowtimeService;
    @MockitoBean AdminBookingService adminBookingService;
    @MockitoBean DashboardService dashboardService;   // import com.example.cinema.dashboard.DashboardService
    @MockitoBean PosterService posterService;
    @MockitoBean PosterStorage posterStorage;   // imports: com.example.cinema.movie.PosterService / PosterStorage / MovieResponse

    private static final String VALID_BODY = """
            {"showtimeId":1,"customerName":"Ana","customerEmail":"ana@example.com","seatIds":[1,2]}
            """;

    @Test
    void createBooking_returns201WithLocationHeader() throws Exception {
        BookingResponse response = new BookingResponse(10L, 1L, "Ana", "ana@example.com",
                BookingStatus.CONFIRMED, new BigDecimal("25.00"), Instant.parse("2026-12-03T08:30:00Z"),
                List.of(new BookingResponse.BookedSeat(1L, "A", 1, new BigDecimal("12.50"))));
        given(bookingService.createBooking(any())).willReturn(response);

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/api/bookings/10")))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.totalAmount").value(25.00))
                .andExpect(jsonPath("$.seats[0].rowLabel").value("A"));
    }

    @Test
    void seatConflict_returns409WithCodeAndSeatIds() throws Exception {
        given(bookingService.createBooking(any())).willThrow(new SeatUnavailableException(List.of(1L, 2L)));

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("SEAT_UNAVAILABLE"))
                .andExpect(jsonPath("$.seatIds.length()").value(2))
                .andExpect(jsonPath("$.path").value("/api/bookings"));
    }

    @Test
    void invalidBody_returns400WithFieldErrors() throws Exception {
        String bad = """
                {"showtimeId":1,"customerName":"","customerEmail":"not-an-email","seatIds":[]}
                """;

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.customerName").exists())
                .andExpect(jsonPath("$.fieldErrors.customerEmail").exists())
                .andExpect(jsonPath("$.fieldErrors.seatIds").exists());
    }

    @Test
    void invalidBookingRule_returns400() throws Exception {
        given(bookingService.createBooking(any())).willThrow(new InvalidBookingException("One or more seats do not exist"));

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_BOOKING"));
    }

    @Test
    void malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void unknownShowtime_returns404() throws Exception {
        given(seatMapService.getSeatMap(999L)).willThrow(new ResourceNotFoundException("Showtime", 999L));

        mockMvc.perform(get("/api/showtimes/999/seats"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    @Test
    void badPathVariable_returns400() throws Exception {
        mockMvc.perform(get("/api/showtimes/abc/seats"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void unknownUrl_anonymous_is404NotA500() throws Exception {
        mockMvc.perform(get("/api/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REQUEST_ERROR"));
    }

    @Test
    void unexpectedException_onBooking_returnsGeneric500WithoutLeakingDetails() throws Exception {
        given(bookingService.getBooking(1L)).willThrow(new IllegalStateException("secret SQL detail"));

        mockMvc.perform(get("/api/bookings/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("secret"))));
    }

    @Test
    void seatMapIsNeverCached() throws Exception {
        given(seatMapService.getSeatMap(1L)).willReturn(
                new SeatMapResponse(1L, "Movie", "Hall 1", Instant.now(), List.of()));

        mockMvc.perform(get("/api/showtimes/1/seats"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"));   // polling depends on this
    }

    @Test
    void corsPreflight_allowsTheReactOrigin() throws Exception {
        mockMvc.perform(options("/api/bookings")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void corsPreflight_rejectsOtherOrigins() throws Exception {
        mockMvc.perform(options("/api/bookings")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unknownUrl_authenticated_is404NotA500() throws Exception {
        // deny-by-default means anonymous callers get 401 first, so authenticate to reach the 404
        mockMvc.perform(get("/api/nope").with(jwt()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REQUEST_ERROR"));
    }

    @Test
    void unexpectedException_onSeatMap_returnsGeneric500WithoutLeakingDetails() throws Exception {
        // moved to a public endpoint, since /api/bookings/{id} is now admin-only
        given(seatMapService.getSeatMap(1L)).willThrow(new IllegalStateException("secret SQL detail"));

        mockMvc.perform(get("/api/showtimes/1/seats"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("secret"))));
    }

    @Test
    void adminEndpoint_withoutToken_returns401WithJsonBody() throws Exception {
        mockMvc.perform(get("/api/bookings/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void adminEndpoint_withNonAdminToken_returns403() throws Exception {
        mockMvc.perform(get("/api/bookings/1").with(jwt()))   // authenticated, but no ROLE_ADMIN
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void adminEndpoint_withAdminRole_reachesTheController() throws Exception {
        given(bookingService.getBooking(1L)).willThrow(new ResourceNotFoundException("Booking", 1L));

        mockMvc.perform(get("/api/bookings/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isNotFound());            // 404 proves we got past security
    }

    @Test
    void login_withBadCredentials_returns401() throws Exception {
        given(authService.login(any(), any())).willThrow(new BadCredentialsException("bad"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    void login_withBlankFields_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void adminCatalogEndpoints_requireTheAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/movies")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/halls").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void conflictException_returns409WithItsOwnCode() throws Exception {
        org.mockito.Mockito.doThrow(new ConflictException("MOVIE_IN_USE", "Remove its showtimes first."))
                .when(adminMovieService).delete(1L);

        mockMvc.perform(delete("/api/admin/movies/1")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MOVIE_IN_USE"))
                .andExpect(jsonPath("$.message").value("Remove its showtimes first."));
    }

    @Test
    void showtimeOverlap_returns409WithItsCode() throws Exception {
        given(adminShowtimeService.create(any()))
                .willThrow(new ConflictException("SHOWTIME_OVERLAP", "“X” already occupies Hall 1 at that time."));

        mockMvc.perform(post("/api/admin/showtimes")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"movieId":1,"hallId":1,"startsAt":"2999-01-01T10:00:00Z","basePrice":12.50}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SHOWTIME_OVERLAP"));
    }

    @Test
    void showtimeInThePast_failsValidationOnTheStartsAtField() throws Exception {
        mockMvc.perform(post("/api/admin/showtimes")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"movieId":1,"hallId":1,"startsAt":"2020-01-01T10:00:00Z","basePrice":12.50}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.startsAt").exists());
    }

    @Test
    void adminBookingEndpoints_requireTheAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/bookings")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/bookings/1/cancel").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void unknownStatusFilter_returns400() throws Exception {
        mockMvc.perform(get("/api/admin/bookings?status=NOPE")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"));
    }

    @Test
    void cancellingTwice_returns409WithItsCode() throws Exception {
        given(adminBookingService.cancel(1L))
                .willThrow(new ConflictException("BOOKING_ALREADY_CANCELLED", "This booking was already cancelled."));

        mockMvc.perform(post("/api/admin/bookings/1/cancel")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("BOOKING_ALREADY_CANCELLED"));
    }

    @Test
    void dashboard_requiresTheAdminRole() throws Exception {
        mockMvc.perform(get("/api/admin/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/dashboard").with(jwt())).andExpect(status().isForbidden());
    }

    @Test
    void dashboard_badInput_returns400() throws Exception {
        given(dashboardService.get("Mars/Olympus", 14))
                .willThrow(new BadRequestException("zone must be an IANA time zone such as Asia/Colombo"));

        mockMvc.perform(get("/api/admin/dashboard?zone=Mars/Olympus")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    private static final String KEY = "0b0e1c2a-1111-4222-8333-444455556666.png";

    @Test
    void poster_isPublic_andCachedForever() throws Exception {
        given(posterStorage.load(KEY)).willReturn(java.util.Optional.of(new ByteArrayResource(new byte[] {1, 2, 3})));

        mockMvc.perform(get("/api/posters/" + KEY))   // note: no token
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("immutable")));
    }

    @Test
    void unknownOrMalformedPoster_is404() throws Exception {
        given(posterStorage.load(KEY)).willReturn(java.util.Optional.empty());
        mockMvc.perform(get("/api/posters/" + KEY)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/posters/evil.exe")).andExpect(status().isNotFound());
    }

    @Test
    void posterUpload_requiresTheAdminRole() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "p.png", "image/png", new byte[] {1});

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/movies/1/poster").file(file))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/movies/1/poster").file(file).with(jwt()))
                .andExpect(status().isForbidden());
    }

    @Test
    void posterUpload_asAdmin_returnsTheUpdatedMovie() throws Exception {
        given(posterService.upload(eq(1L), any())).willReturn(
                new MovieResponse(1L, "Dune", null, 155, "/api/posters/" + KEY));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/movies/1/poster")
                        .file(new MockMultipartFile("file", "p.png", "image/png", new byte[] {1}))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.posterUrl").value("/api/posters/" + KEY));
    }

    @Test
    void tooLargeUpload_returns413WithItsCode() throws Exception {
        given(posterService.upload(eq(1L), any())).willThrow(new MaxUploadSizeExceededException(2_097_152));

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/admin/movies/1/poster")
                        .file(new MockMultipartFile("file", "p.png", "image/png", new byte[] {1}))
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));
    }
}