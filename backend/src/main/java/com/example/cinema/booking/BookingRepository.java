package com.example.cinema.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    // Just the ID of the owning showtime, so cancel() can lock it BEFORE loading the booking entity.
    @Query("select b.showtime.id from Booking b where b.id = :id")
    Optional<Long> findShowtimeIdByBookingId(@Param("id") Long id);
}