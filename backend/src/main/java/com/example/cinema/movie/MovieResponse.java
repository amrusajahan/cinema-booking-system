package com.example.cinema.movie;

public record MovieResponse(Long id, String title, String description, int durationMinutes) {
    public static MovieResponse from(Movie m) {
        return new MovieResponse(m.getId(), m.getTitle(), m.getDescription(), m.getDurationMinutes());
    }
}