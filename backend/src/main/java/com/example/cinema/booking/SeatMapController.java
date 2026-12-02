package com.example.cinema.booking;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/showtimes")
public class SeatMapController {

    private final SeatMapService seatMapService;

    public SeatMapController(SeatMapService seatMapService) {
        this.seatMapService = seatMapService;
    }

    @GetMapping("/{showtimeId}/seats")
    public ResponseEntity<SeatMapResponse> getSeatMap(@PathVariable Long showtimeId) {
        // no-store: availability changes constantly, so never let a browser or proxy
        // serve a stale copy. Step 6's polling depends on this.
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(seatMapService.getSeatMap(showtimeId));
    }
}