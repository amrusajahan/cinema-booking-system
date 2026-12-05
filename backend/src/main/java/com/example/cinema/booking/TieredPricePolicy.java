package com.example.cinema.booking;

import com.example.cinema.hall.Seat;
import com.example.cinema.hall.SeatType;
import com.example.cinema.showtime.Showtime;
import java.math.BigDecimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Base price from the showtime, plus a flat surcharge for premium seats. */
@Component
public class TieredPricePolicy implements PricingPolicy {

    private final BigDecimal premiumSurcharge;

    public TieredPricePolicy(@Value("${app.pricing.premium-surcharge:4.00}") BigDecimal premiumSurcharge) {
        this.premiumSurcharge = premiumSurcharge;
    }

    @Override
    public BigDecimal priceFor(Showtime showtime, Seat seat) {
        BigDecimal price = showtime.getBasePrice();
        return seat.getSeatType() == SeatType.PREMIUM ? price.add(premiumSurcharge) : price;
    }
}