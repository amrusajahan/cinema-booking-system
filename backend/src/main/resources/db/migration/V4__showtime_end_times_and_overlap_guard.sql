CREATE EXTENSION IF NOT EXISTS btree_gist;

ALTER TABLE showtimes ADD COLUMN ends_at TIMESTAMPTZ;

-- Backfill: movie length + 15 minute cleaning buffer (matches app.scheduling.cleaning-buffer-minutes)
UPDATE showtimes s
SET ends_at = s.starts_at
    + interval '1 minute' * ((SELECT m.duration_minutes FROM movies m WHERE m.id = s.movie_id) + 15);

-- Resolve existing overlaps. Shows are handled in id order: an unbooked show moves forward
-- one day at a time until it no longer clashes with an earlier show or any booked show.
-- Booked shows never move (customers hold tickets for those times).
DO $$
DECLARE
cur RECORD;
BEGIN
FOR cur IN SELECT id FROM showtimes ORDER BY id LOOP
        IF NOT EXISTS (SELECT 1 FROM bookings b WHERE b.showtime_id = cur.id) THEN
            WHILE EXISTS (
                SELECT 1
                FROM showtimes x
                JOIN showtimes o ON o.hall_id = x.hall_id AND o.id <> x.id
                WHERE x.id = cur.id
                  AND tstzrange(o.starts_at, o.ends_at) && tstzrange(x.starts_at, x.ends_at)
                  AND (o.id < x.id OR EXISTS (SELECT 1 FROM bookings bo WHERE bo.showtime_id = o.id))
            ) LOOP
UPDATE showtimes
SET starts_at = starts_at + interval '1 day',
    ends_at   = ends_at   + interval '1 day'
WHERE id = cur.id;
END LOOP;
END IF;
END LOOP;
END $$;

ALTER TABLE showtimes ALTER COLUMN ends_at SET NOT NULL;
ALTER TABLE showtimes ADD CONSTRAINT ck_showtimes_range CHECK (ends_at > starts_at);

-- THE safety net: no two showtimes in one hall may overlap in time.
ALTER TABLE showtimes ADD CONSTRAINT ex_showtimes_no_overlap
    EXCLUDE USING gist (hall_id WITH =, tstzrange(starts_at, ends_at) WITH &&);