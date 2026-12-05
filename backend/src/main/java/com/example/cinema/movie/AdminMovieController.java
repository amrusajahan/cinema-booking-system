package com.example.cinema.movie;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/movies")   // covered by the /api/admin/** ADMIN rule from Step 8
public class AdminMovieController {

    private final AdminMovieService service;

    public AdminMovieController(AdminMovieService service) {
        this.service = service;
    }

    @GetMapping
    public List<MovieResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)   // no Location header: we have no GET-by-id, and the body carries the new id
    public MovieResponse create(@Valid @RequestBody MovieRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public MovieResponse update(@PathVariable Long id, @Valid @RequestBody MovieRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}