ALTER TABLE stops
    ADD COLUMN IF NOT EXISTS location_type INT,
    ADD COLUMN IF NOT EXISTS parent_station TEXT;
