package com.example.cinema.dashboard;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/dashboard")   // covered by the /api/admin/** ADMIN rule
public class DashboardController {

    private final DashboardService service;

    public DashboardController(DashboardService service) {
        this.service = service;
    }

    @GetMapping
    public DashboardResponse get(@RequestParam(defaultValue = "UTC") String zone,
                                 @RequestParam(defaultValue = "14") int days) {
        return service.get(zone, days);
    }
}