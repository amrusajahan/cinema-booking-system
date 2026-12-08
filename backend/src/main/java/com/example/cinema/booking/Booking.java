package com.example.cinema.booking;

import com.example.cinema.showtime.Showtime;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "showtime_id", nullable = false)
    private Showtime showtime;

    @Column(name = "customer_name", nullable = false, length = 100)
    private String customerName;

    @Column(name = "customer_email", nullable = false, length = 255)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    // A booking owns its seat lines: saving the booking saves them too.
    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<BookingSeat> seats = new ArrayList<>();

    protected Booking() { }

    public Booking(Showtime showtime, String customerName, String customerEmail) {
        this.showtime = showtime;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.status = BookingStatus.CONFIRMED;   // becomes PENDING when payments arrive
        this.createdAt = Instant.now();
    }

    /** Keeps both sides of the relationship and the total consistent. */
    public void addSeat(BookingSeat line) {
        seats.add(line);
        totalAmount = totalAmount.add(line.getPrice());
    }

    public Long getId() { return id; }
    public Showtime getShowtime() { return showtime; }
    public String getCustomerName() { return customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public BookingStatus getStatus() { return status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public Instant getCreatedAt() { return createdAt; }
    public List<BookingSeat> getSeats() { return seats; }

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    /** Cancels the booking and frees every seat it held. totalAmount stays as the record of what was charged. */
    public void cancel(Instant when) {
        this.status = BookingStatus.CANCELLED;
        this.cancelledAt = when;
        seats.forEach(line -> line.release(when));
    }

    public Instant getCancelledAt() { return cancelledAt; }
}