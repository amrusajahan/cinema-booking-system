package com.example.cinema.booking;

import com.example.cinema.common.PageResponse;
import java.time.Instant;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/bookings")
public class AdminBookingController {

    private final AdminBookingService service;

    public AdminBookingController(AdminBookingService service) {
        this.service = service;
    }

    // An unknown ?status=NOPE or a malformed ?from= fails type conversion, which our
    // GlobalExceptionHandler already turns into a 400 MALFORMED_REQUEST.
    @GetMapping
    public PageResponse<AdminBookingResponse> search(
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Long showtimeId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String dir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.search(new BookingSearch(status, showtimeId, from, to, q, sortBy, dir, page, size));
    }

    @PostMapping("/{id}/cancel")
    public AdminBookingResponse cancel(@PathVariable Long id) {
        return service.cancel(id);
    }
}