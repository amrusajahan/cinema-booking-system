package com.example.cinema.booking;

import com.example.cinema.hall.Seat;
import com.example.cinema.showtime.Showtime;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component   // registers it as a Spring bean so it can be injected
class BasePricePolicy implements PricingPolicy {

    @Override
    public BigDecimal priceFor(Showtime showtime, Seat seat) {
        return showtime.getBasePrice();   // later: add a premium for SeatType.PREMIUM
    }
}