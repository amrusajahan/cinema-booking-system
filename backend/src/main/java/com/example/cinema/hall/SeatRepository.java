package com.example.cinema.hall;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    // Derived query: WHERE hall_id = ? ORDER BY row_label, seat_number
    // "HallId" traverses the relationship: seat.hall.id
    List<Seat> findByHallIdOrderByRowLabelAscSeatNumberAsc(Long hallId);
}