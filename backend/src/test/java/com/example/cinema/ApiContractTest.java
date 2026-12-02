package com.example.cinema;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.cinema.booking.*;
import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.showtime.ShowtimeService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest   // web layer only: controllers + advice + CORS config. No DB, no real services.
class ApiContractTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean BookingService bookingService;
    @MockitoBean SeatMapService seatMapService;
    @MockitoBean ShowtimeService showtimeService;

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
    void unknownUrl_is404NotA500() throws Exception {
        mockMvc.perform(get("/api/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("REQUEST_ERROR"));
    }

    @Test
    void unexpectedException_returnsGeneric500WithoutLeakingDetails() throws Exception {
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
}