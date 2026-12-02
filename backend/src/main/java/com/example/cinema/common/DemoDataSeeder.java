package com.example.cinema.common;

import com.example.cinema.hall.Hall;
import com.example.cinema.hall.HallRepository;
import com.example.cinema.movie.Movie;
import com.example.cinema.movie.MovieRepository;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the next 7 days of demo showtimes available. Active only when app.demo-data.enabled=true. */
@Component
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {   // runs once, right after startup

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
    private static final int[] START_HOURS = {10, 13, 16, 19, 22};   // 3h apart: no overlap for 2h movies

    private final MovieRepository movieRepository;
    private final HallRepository hallRepository;
    private final ShowtimeRepository showtimeRepository;

    public DemoDataSeeder(MovieRepository movieRepository, HallRepository hallRepository,
                          ShowtimeRepository showtimeRepository) {
        this.movieRepository = movieRepository;
        this.hallRepository = hallRepository;
        this.showtimeRepository = showtimeRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<Movie> movies = movieRepository.findAll();
        List<Hall> halls = hallRepository.findAll();
        if (movies.isEmpty() || halls.isEmpty()) {
            return;
        }
        Hall hall = halls.get(0);
        ZoneId zone = ZoneId.systemDefault();
        int created = 0;

        for (int day = 0; day < 7; day++) {
            LocalDate date = LocalDate.now(zone).plusDays(day);
            for (int slot = 0; slot < START_HOURS.length; slot++) {
                Instant start = date.atTime(START_HOURS[slot], 0).atZone(zone).toInstant();
                if (!start.isAfter(Instant.now())
                        || showtimeRepository.existsByHallIdAndStartsAt(hall.getId(), start)) {
                    continue;
                }
                Movie movie = movies.get(slot % movies.size());
                showtimeRepository.save(new Showtime(movie, hall, start, new BigDecimal("12.50")));
                created++;
            }
        }
        log.info("Demo data: created {} showtimes", created);
    }
}