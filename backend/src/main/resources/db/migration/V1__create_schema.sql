CREATE TABLE movies (
                        id               BIGSERIAL PRIMARY KEY,
                        title            VARCHAR(200) NOT NULL,
                        description      TEXT,
                        duration_minutes INT          NOT NULL CHECK (duration_minutes > 0)
);

CREATE TABLE halls (
                       id   BIGSERIAL PRIMARY KEY,
                       name VARCHAR(100) NOT NULL UNIQUE
);

CREATE TABLE seats (
                       id          BIGSERIAL PRIMARY KEY,
                       hall_id     BIGINT      NOT NULL REFERENCES halls (id),
                       row_label   VARCHAR(5)  NOT NULL,
                       seat_number INT         NOT NULL CHECK (seat_number > 0),
                       seat_type   VARCHAR(20) NOT NULL DEFAULT 'STANDARD',
                       CONSTRAINT uq_seat_position UNIQUE (hall_id, row_label, seat_number)
);

CREATE TABLE showtimes (
                           id         BIGSERIAL PRIMARY KEY,
                           movie_id   BIGINT         NOT NULL REFERENCES movies (id),
                           hall_id    BIGINT         NOT NULL REFERENCES halls (id),
                           starts_at  TIMESTAMPTZ    NOT NULL,
                           base_price NUMERIC(10, 2) NOT NULL CHECK (base_price >= 0)
);
CREATE INDEX idx_showtimes_movie     ON showtimes (movie_id);
CREATE INDEX idx_showtimes_starts_at ON showtimes (starts_at);

CREATE TABLE bookings (
                          id             BIGSERIAL PRIMARY KEY,
                          showtime_id    BIGINT         NOT NULL REFERENCES showtimes (id),
                          customer_name  VARCHAR(100)   NOT NULL,
                          customer_email VARCHAR(255)   NOT NULL,
                          status         VARCHAR(20)    NOT NULL,
                          total_amount   NUMERIC(10, 2) NOT NULL,
                          created_at     TIMESTAMPTZ    NOT NULL DEFAULT now()
);
CREATE INDEX idx_bookings_showtime ON bookings (showtime_id);

CREATE TABLE booking_seats (
                               id          BIGSERIAL PRIMARY KEY,
                               booking_id  BIGINT         NOT NULL REFERENCES bookings (id) ON DELETE CASCADE,
                               showtime_id BIGINT         NOT NULL REFERENCES showtimes (id),
                               seat_id     BIGINT         NOT NULL REFERENCES seats (id),
                               price       NUMERIC(10, 2) NOT NULL,

    -- THE double-booking safety net: a seat can appear only once per showtime.
                               CONSTRAINT uq_showtime_seat UNIQUE (showtime_id, seat_id)
);
CREATE INDEX idx_booking_seats_booking ON booking_seats (booking_id);