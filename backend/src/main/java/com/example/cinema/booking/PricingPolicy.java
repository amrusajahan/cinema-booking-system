
package com.example.cinema.booking;

import com.example.cinema.hall.Seat;
import com.example.cinema.showtime.Showtime;
import java.math.BigDecimal;

public interface PricingPolicy {
    BigDecimal priceFor(Showtime showtime, Seat seat);
}