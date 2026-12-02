package com.example.cinema.showtime;

import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShowtimeService {

    private final ShowtimeRepository showtimeRepository;

    public ShowtimeService(ShowtimeRepository showtimeRepository) {
        this.showtimeRepository = showtimeRepository;
    }

    @Transactional(readOnly = true)
    public List<ShowtimeResponse> listUpcoming() {
        return showtimeRepository.findUpcoming(Instant.now()).stream()
                .map(ShowtimeResponse::from)
                .toList();
    }
}