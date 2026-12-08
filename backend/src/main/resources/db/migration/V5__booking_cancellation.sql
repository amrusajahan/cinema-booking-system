-- A seat line now keeps its history after cancellation; only ACTIVE lines (released_at IS NULL) hold a seat.
ALTER TABLE booking_seats ADD COLUMN released_at TIMESTAMPTZ;

ALTER TABLE booking_seats DROP CONSTRAINT uq_showtime_seat;

-- The new safety net: a seat can be active at most once per showtime.
-- Any number of released (historical) lines for the same seat may coexist with it.
CREATE UNIQUE INDEX uq_showtime_seat_active
    ON booking_seats (showtime_id, seat_id)
    WHERE released_at IS NULL;

ALTER TABLE bookings ADD COLUMN cancelled_at TIMESTAMPTZ;

-- Support the admin list: newest first, and filter by status.
CREATE INDEX idx_bookings_created_at ON bookings (created_at DESC);
CREATE INDEX idx_bookings_status     ON bookings (status);