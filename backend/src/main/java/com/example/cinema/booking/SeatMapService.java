package com.example.cinema.booking;

import com.example.cinema.common.ResourceNotFoundException;
import com.example.cinema.hall.Seat;
import com.example.cinema.hall.SeatRepository;
import com.example.cinema.showtime.Showtime;
import com.example.cinema.showtime.ShowtimeRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Qualifier;

@Service
public class SeatMapService {

    private final ShowtimeRepository showtimeRepository;
    private final SeatRepository seatRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final PricingPolicy pricingPolicy;

    public SeatMapService(ShowtimeRepository showtimeRepository,
                          SeatRepository seatRepository,
                          BookingSeatRepository bookingSeatRepository,
                          @Qualifier("tieredPricePolicy") PricingPolicy pricingPolicy) {
        this.showtimeRepository = showtimeRepository;
        this.seatRepository = seatRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.pricingPolicy = pricingPolicy;
    }

    // readOnly = true: a hint that lets Hibernate skip dirty-checking and lets the
    // driver/DB optimize. It also documents intent: this method never writes.
    @Transactional(readOnly = true)
    public SeatMapResponse getSeatMap(Long showtimeId) {
        Showtime showtime = showtimeRepository.findDetailsById(showtimeId)
                .orElseThrow(() -> new ResourceNotFoundException("Showtime", showtimeId));

        List<Seat> seats = seatRepository
                .findByHallIdOrderByRowLabelAscSeatNumberAsc(showtime.getHall().getId());
        Set<Long> booked = new HashSet<>(bookingSeatRepository.findBookedSeatIds(showtimeId));

        List<SeatMapResponse.SeatStatus> seatStatuses = seats.stream()
                .map(s -> new SeatMapResponse.SeatStatus(
                        s.getId(), s.getRowLabel(), s.getSeatNumber(), s.getSeatType(),
                        pricingPolicy.priceFor(showtime, s), booked.contains(s.getId())))
                .toList();

        return new SeatMapResponse(
                showtime.getId(),
                showtime.getMovie().getTitle(),
                showtime.getHall().getName(),
                showtime.getStartsAt(),
                seatStatuses);
    }
}