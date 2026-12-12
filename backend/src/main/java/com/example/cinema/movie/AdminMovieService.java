package com.example.cinema.movie;

import com.example.cinema.common.ConflictException;
import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.showtime.ShowtimeRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.cinema.common.AfterCommit;

@Service
public class AdminMovieService {

    private final MovieRepository movieRepository;
    private final ShowtimeRepository showtimeRepository;
    private final PosterStorage posterStorage;

    public AdminMovieService(MovieRepository movieRepository, ShowtimeRepository showtimeRepository,
                             PosterStorage posterStorage) {
        this.movieRepository = movieRepository;
        this.showtimeRepository = showtimeRepository;
        this.posterStorage = posterStorage;
    }

    @Transactional(readOnly = true)
    public List<MovieResponse> list() {
        return movieRepository.findAllByOrderByTitleAsc().stream().map(MovieResponse::from).toList();
    }

    @Transactional
    public MovieResponse create(MovieRequest request) {
        Movie movie = movieRepository.save(new Movie(
                request.title().trim(), blankToNull(request.description()), request.durationMinutes()));
        return MovieResponse.from(movie);
    }

    @Transactional
    public MovieResponse update(Long id, MovieRequest request) {
        Movie movie = find(id);
        movie.update(request.title().trim(), blankToNull(request.description()), request.durationMinutes());
        return MovieResponse.from(movie);   // no save(): dirty checking writes the UPDATE at commit
    }

    @Transactional
    public void delete(Long id) {
        Movie movie = find(id);
        long showtimes = showtimeRepository.countByMovieId(id);
        if (showtimes > 0) {
            throw new ConflictException("MOVIE_IN_USE", "\"" + movie.getTitle() + "\" has " + showtimes
                    + (showtimes == 1 ? " showtime" : " showtimes") + ". Remove them first.");
        }
        String posterKey = movie.getPosterKey();
        movieRepository.delete(movie);
        if (posterKey != null) {
            AfterCommit.run(() -> posterStorage.delete(posterKey));
        }
    }

    private Movie find(Long id) {
        return movieRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Movie", id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Points the movie at a new poster (or null to remove it). The OLD file is deleted after commit. */
    @Transactional
    public MovieResponse replacePoster(Long id, String newKey) {
        Movie movie = find(id);
        String oldKey = movie.getPosterKey();
        movie.changePoster(newKey);
        if (oldKey != null) {
            AfterCommit.run(() -> posterStorage.delete(oldKey));
        }
        return MovieResponse.from(movie);
    }
}