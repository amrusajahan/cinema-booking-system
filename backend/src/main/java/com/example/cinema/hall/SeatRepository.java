package com.example.cinema.hall;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    // Derived query: WHERE hall_id = ? ORDER BY row_label, seat_number
    // "HallId" traverses the relationship: seat.hall.id
    List<Seat> findByHallIdOrderByRowLabelAscSeatNumberAsc(Long hallId);

    List<Seat> findByHallIdIn(Collection<Long> hallIds);

    // One DELETE statement instead of N. Flush first so pending changes aren't lost,
    // clear after so the persistence context doesn't keep ghosts of the deleted rows.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Seat s where s.hall.id = :hallId")
    void deleteAllByHallId(@Param("hallId") Long hallId);

    interface HallSeatCount {
        Long getHallId();
        long getSeats();
    }

    @Query("""
            select s.hall.id as hallId, count(s) as seats
            from Seat s where s.hall.id in :hallIds group by s.hall.id
            """)
    List<HallSeatCount> countByHall(@Param("hallIds") Collection<Long> hallIds);

    long countByHallId(Long hallId);
}