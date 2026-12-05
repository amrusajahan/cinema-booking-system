package com.example.cinema.hall;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/halls")
public class AdminHallController {

    private final AdminHallService service;

    public AdminHallController(AdminHallService service) {
        this.service = service;
    }

    @GetMapping
    public List<HallResponse> list() {
        return service.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HallResponse create(@Valid @RequestBody HallRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public HallResponse update(@PathVariable Long id, @Valid @RequestBody HallRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}