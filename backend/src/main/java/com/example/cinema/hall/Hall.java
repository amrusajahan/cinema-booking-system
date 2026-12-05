package com.example.cinema.hall;

import jakarta.persistence.*;

@Entity
@Table(name = "halls")
public class Hall {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    protected Hall() { }

    public Hall(String name) { this.name = name; }

    public Long getId() { return id; }
    public String getName() { return name; }

    public void rename(String name) { this.name = name; }
}