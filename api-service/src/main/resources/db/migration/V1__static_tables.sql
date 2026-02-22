CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE IF NOT EXISTS stops (
  stop_id TEXT PRIMARY KEY,
  stop_name TEXT NOT NULL,
  stop_lat DOUBLE PRECISION NOT NULL,
  stop_lon DOUBLE PRECISION NOT NULL,
  geom GEOGRAPHY(POINT, 4326)
);

CREATE TABLE IF NOT EXISTS routes (
  route_id TEXT PRIMARY KEY,
  route_short_name TEXT,
  route_long_name TEXT,
  route_type INT
);

CREATE TABLE IF NOT EXISTS trips (
  trip_id TEXT PRIMARY KEY,
  route_id TEXT NOT NULL REFERENCES routes(route_id),
  service_id TEXT,
  direction_id INT,
  shape_id TEXT
);

CREATE TABLE IF NOT EXISTS stop_times (
  trip_id TEXT NOT NULL REFERENCES trips(trip_id),
  stop_id TEXT NOT NULL REFERENCES stops(stop_id),
  stop_sequence INT NOT NULL,
  arrival_time TEXT,
  departure_time TEXT,
  PRIMARY KEY (trip_id, stop_sequence)
);

CREATE INDEX IF NOT EXISTS idx_stop_times_stop_id
ON stop_times(stop_id);
