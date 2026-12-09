package com.example.cinema.showtime;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;

import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.domain.Pageable;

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

    interface BookedSeatCount {          // projection: receives the aliased columns below
        Long getShowtimeId();
        long getSeats();
    }

    // Everything that hasn't finished by :from (use Instant.EPOCH for "all of history")
    @Query("""
            select s from Showtime s
            join fetch s.movie
            join fetch s.hall
            where s.endsAt > :from
            order by s.startsAt
            """)
    List<Showtime> findEndingAfter(@Param("from") Instant from);

    // Two time ranges overlap when each starts before the other ends. Back-to-back does NOT overlap.
    @Query("""
            select s from Showtime s
            join fetch s.movie
            where s.hall.id = :hallId
              and s.startsAt < :endsAt
              and s.endsAt > :startsAt
              and s.id <> :excludeId
            order by s.startsAt
            """)
    List<Showtime> findOverlapping(@Param("hallId") Long hallId,
                                   @Param("startsAt") Instant startsAt,
                                   @Param("endsAt") Instant endsAt,
                                   @Param("excludeId") Long excludeId);   // pass -1L when creating

    // JPQL names entities, so no Java import from the booking package is needed.
    @Query("""
            select bs.showtime.id as showtimeId, count(bs) as seats
            from BookingSeat bs
            where bs.showtime.id in :ids and bs.releasedAt is null
            group by bs.showtime.id
            """)
    List<BookedSeatCount> countBookedSeats(@Param("ids") Collection<Long> ids);

    @Query("select count(bs) from BookingSeat bs where bs.showtime.id = :id and bs.releasedAt is null")
    long countBookedSeatsFor(@Param("id") Long id);

    @Query("select count(b) from Booking b where b.showtime.id = :id")
    long countBookings(@Param("id") Long id);

    @Query("""
            select s from Showtime s
            join fetch s.movie
            join fetch s.hall
            where s.startsAt > :from and s.startsAt < :to
            order by s.startsAt
            """)
    List<Showtime> findStartingBetween(@Param("from") Instant from, @Param("to") Instant to);
}