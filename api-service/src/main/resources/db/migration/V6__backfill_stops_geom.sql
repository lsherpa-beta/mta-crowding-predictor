UPDATE stops
SET geom = ST_SetSRID(ST_MakePoint(stop_lon, stop_lat), 4326)::geography
WHERE geom IS NULL;

CREATE INDEX IF NOT EXISTS idx_stops_geom
    ON stops USING GIST (geom);
