package com.example.cinema.showtime;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/showtimes")
public class AdminShowtimeController {

    private final AdminShowtimeService service;

    public AdminShowtimeController(AdminShowtimeService service) {
        this.service = service;
    }

    @GetMapping
    public List<AdminShowtimeResponse> list(@RequestParam(defaultValue = "false") boolean includePast) {
        return service.list(includePast);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminShowtimeResponse create(@Valid @RequestBody ShowtimeRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public AdminShowtimeResponse update(@PathVariable Long id, @Valid @RequestBody ShowtimeRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}