package com.example.cinema.movie;

import jakarta.persistence.*;

@Entity
@Table(name = "movies")
public class Movie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    private String description;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    protected Movie() { }   // required by JPA

    public Movie(String title, String description, int durationMinutes) {
        this.title = title;
        this.description = description;
        this.durationMinutes = durationMinutes;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getDurationMinutes() { return durationMinutes; }

    public void update(String title, String description, int durationMinutes) {
        this.title = title;
        this.description = description;
        this.durationMinutes = durationMinutes;
    }

    @Column(name = "poster_key", length = 100)
    private String posterKey;

    public String getPosterKey() { return posterKey; }

    public void changePoster(String posterKey) { this.posterKey = posterKey; }
}