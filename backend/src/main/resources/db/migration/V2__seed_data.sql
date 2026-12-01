INSERT INTO halls (name) VALUES ('Hall 1');

-- 5 rows (A-E) x 6 seats = 30 seats
INSERT INTO seats (hall_id, row_label, seat_number, seat_type)
SELECT (SELECT id FROM halls WHERE name = 'Hall 1'), r.row_label, n.seat_number, 'STANDARD'
FROM unnest(ARRAY['A', 'B', 'C', 'D', 'E']) AS r (row_label)
         CROSS JOIN generate_series(1, 6) AS n (seat_number);

INSERT INTO movies (title, description, duration_minutes) VALUES
                                                              ('The Last Orbit',  'A crew races to repair a failing space station.', 128),
                                                              ('Midnight Bakery', 'A comedy about a bakery that only opens at night.', 102);

-- Showtimes relative to "now" so the demo data is always in the future
INSERT INTO showtimes (movie_id, hall_id, starts_at, base_price)
SELECT m.id, h.id, date_trunc('day', now()) + interval '1 day' + t.offset_time, 12.50
FROM movies m
    CROSS JOIN halls h
    CROSS JOIN (VALUES (interval '14 hours'), (interval '18 hours'), (interval '21 hours')) AS t (offset_time)
WHERE h.name = 'Hall 1';