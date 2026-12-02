package com.example.cinema.booking;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {

    // Powers the seat map: which seats are taken for this showtime?
    // Returns only IDs (not entities), which is cheaper and all we need.
    @Query("select bs.seat.id from BookingSeat bs where bs.showtime.id = :showtimeId")
    List<Long> findBookedSeatIds(@Param("showtimeId") Long showtimeId);

    // Powers friendly conflict messages: of the seats the user wants, which are already taken?
    @Query("""
            select bs.seat.id from BookingSeat bs
            where bs.showtime.id = :showtimeId and bs.seat.id in :seatIds
            """)
    List<Long> findBookedSeatIdsAmong(@Param("showtimeId") Long showtimeId,
                                      @Param("seatIds") Collection<Long> seatIds);
}