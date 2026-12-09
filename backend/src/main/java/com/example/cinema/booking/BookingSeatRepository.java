package com.example.cinema.booking;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.Instant;
import org.springframework.data.domain.Pageable;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {

    @Query("""
            select bs.seat.id from BookingSeat bs
            where bs.showtime.id = :showtimeId and bs.releasedAt is null
            """)
    List<Long> findBookedSeatIds(@Param("showtimeId") Long showtimeId);

    @Query("""
            select bs.seat.id from BookingSeat bs
            where bs.showtime.id = :showtimeId and bs.seat.id in :seatIds and bs.releasedAt is null
            """)
    List<Long> findBookedSeatIdsAmong(@Param("showtimeId") Long showtimeId,
                                      @Param("seatIds") Collection<Long> seatIds);

    // NEW: the seat lines (with their seats) for one page of bookings, in a single query
    @Query("select bs from BookingSeat bs join fetch bs.seat where bs.booking.id in :bookingIds")
    List<BookingSeat> findLinesWithSeats(@Param("bookingIds") Collection<Long> bookingIds);

    interface MovieSales {
        Long getMovieId();
        String getTitle();
        long getTickets();
        BigDecimal getRevenue();
    }

    @Query("""
            select m.id as movieId, m.title as title, count(bs) as tickets, sum(bs.price) as revenue
            from BookingSeat bs
            join bs.booking b
            join bs.showtime s
            join s.movie m
            where b.status = :status and b.createdAt >= :from and b.createdAt < :to
            group by m.id, m.title
            order by sum(bs.price) desc, m.title
            """)
    List<MovieSales> topMovies(@Param("status") BookingStatus status,
                               @Param("from") Instant from,
                               @Param("to") Instant to,
                               Pageable pageable);   // PageRequest.of(0, 5) acts as "LIMIT 5"
}