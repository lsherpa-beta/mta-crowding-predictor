CREATE INDEX IF NOT EXISTS idx_stops_name_lower
    ON stops (LOWER(stop_name));
