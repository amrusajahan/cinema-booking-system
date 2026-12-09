package com.example.cinema.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    // Just the ID of the owning showtime, so cancel() can lock it BEFORE loading the booking entity.
    @Query("select b.showtime.id from Booking b where b.id = :id")
    Optional<Long> findShowtimeIdByBookingId(@Param("id") Long id);

    interface DailySales {
        String getDay();          // "2026-12-08", already in the requested time zone
        long getBookings();
        BigDecimal getRevenue();
        long getTickets();
    }

    // Native: JPQL can't express AT TIME ZONE. All values are bound parameters.
    // CAST(:zone AS text) tells Postgres the parameter's type (otherwise: "could not determine data type").
    // to_char gives us a plain string, which avoids driver-specific date type conversions.
    @Query(value = """
            SELECT to_char(CAST(b.created_at AT TIME ZONE CAST(:zone AS text) AS date), 'YYYY-MM-DD') AS day,
                   COUNT(*)                          AS bookings,
                   SUM(b.total_amount)               AS revenue,
                   CAST(SUM(t.tickets) AS bigint)    AS tickets
            FROM bookings b
            JOIN (SELECT booking_id, COUNT(*) AS tickets FROM booking_seats GROUP BY booking_id) t
                 ON t.booking_id = b.id
            WHERE b.status = 'CONFIRMED'
              AND b.created_at >= :from AND b.created_at < :to
            GROUP BY 1
            ORDER BY 1
            """, nativeQuery = true)
    List<DailySales> dailySales(@Param("zone") String zone,
                                @Param("from") Instant from,
                                @Param("to") Instant to);

    @Query("""
            select count(b) from Booking b
            where b.status = :status and b.cancelledAt >= :from and b.cancelledAt < :to
            """)
    long countCancelledBetween(@Param("status") BookingStatus status,
                               @Param("from") Instant from,
                               @Param("to") Instant to);
}