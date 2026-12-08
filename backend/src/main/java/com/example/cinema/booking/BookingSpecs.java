package com.example.cinema.booking;

import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import org.springframework.data.jpa.domain.Specification;

/** Small, composable filters. The service ANDs together only the ones the caller asked for. */
final class BookingSpecs {

    private BookingSpecs() { }

    /** Always applied: loads showtime + movie + hall in the same query (to-one joins are safe with paging). */
    static Specification<Booking> fetchShowtimeDetails() {
        return (root, query, cb) -> {
            // Spring also runs this spec for the COUNT query, where fetching is illegal.
            Class<?> type = query.getResultType();
            if (type != Long.class && type != long.class) {
                var showtime = root.fetch("showtime");
                showtime.fetch("movie");
                showtime.fetch("hall");
            }
            return cb.conjunction();   // "no restriction"
        };
    }

    static Specification<Booking> hasStatus(BookingStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    static Specification<Booking> forShowtime(Long showtimeId) {
        return (root, query, cb) -> cb.equal(root.get("showtime").get("id"), showtimeId);
    }

    static Specification<Booking> createdAtOrAfter(Instant from) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.<Instant>get("createdAt"), from);
    }

    /** Exclusive upper bound, so a UI "to" date can pass the START of the next day. */
    static Specification<Booking> createdBefore(Instant to) {
        return (root, query, cb) -> cb.lessThan(root.<Instant>get("createdAt"), to);
    }

    /** Case-insensitive "contains" on name or email; a number (or #number) also matches the booking id. */
    static Specification<Booking> matchesText(String raw) {
        String q = raw.trim().toLowerCase();
        String pattern = "%" + escapeLike(q) + "%";
        String digits = q.startsWith("#") ? q.substring(1) : q;

        return (root, query, cb) -> {
            Predicate name = cb.like(cb.lower(root.<String>get("customerName")), pattern, '\\');
            Predicate email = cb.like(cb.lower(root.<String>get("customerEmail")), pattern, '\\');
            if (digits.matches("\\d{1,18}")) {
                return cb.or(name, email, cb.equal(root.get("id"), Long.valueOf(digits)));
            }
            return cb.or(name, email);
        };
    }

    // "%" and "_" are LIKE wildcards. Escape them (and the escape character) so users search literally.
    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}