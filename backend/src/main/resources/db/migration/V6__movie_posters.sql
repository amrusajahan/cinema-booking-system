-- The image itself lives in storage (disk now, maybe S3 later); the DB keeps only its key.
ALTER TABLE movies ADD COLUMN poster_key VARCHAR(100);