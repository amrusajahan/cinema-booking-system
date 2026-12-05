package com.example.cinema.showtime;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShowtimeRepository extends JpaRepository<Showtime, Long> {

    // Upcoming showtimes with movie + hall loaded in ONE query (no N+1, no lazy errors)
    @Query("""
            select s from Showtime s
            join fetch s.movie
            join fetch s.hall
            where s.startsAt > :now
            order by s.startsAt
            """)
    List<Showtime> findUpcoming(@Param("now") Instant now);

    // One showtime with movie + hall loaded (for the seat-map header)
    @Query("""
            select s from Showtime s
            join fetch s.movie
            join fetch s.hall
            where s.id = :id
            """)
    Optional<Showtime> findDetailsById(@Param("id") Long id);

    // SELECT ... FOR UPDATE: used by the booking service in Step 4.
    // Must run inside a transaction, or JPA throws TransactionRequiredException.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Showtime s where s.id = :id")
    Optional<Showtime> findByIdForUpdate(@Param("id") Long id);
    boolean existsByHallIdAndStartsAt(Long hallId, Instant startsAt);   // derived query -> SELECT EXISTS

    long countByMovieId(Long movieId);

    boolean existsByHallId(Long hallId);

    // One query: which halls have at least one showtime? Avoids a count query per hall.
    @Query("select distinct s.hall.id from Showtime s")
    List<Long> findHallIdsWithShowtimes();
}