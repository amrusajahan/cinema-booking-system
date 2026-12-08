package com.example.cinema.booking;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
}