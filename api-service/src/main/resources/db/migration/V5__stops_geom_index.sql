CREATE INDEX IF NOT EXISTS idx_stops_geom
    ON stops USING GIST (geom);
