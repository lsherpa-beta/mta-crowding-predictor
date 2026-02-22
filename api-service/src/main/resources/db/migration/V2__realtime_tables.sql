CREATE TABLE IF NOT EXISTS rt_trip_stop_updates (
  trip_id TEXT NOT NULL,
  stop_id TEXT NOT NULL,
  arrival_epoch BIGINT,
  departure_epoch BIGINT,
  delay_sec INT,
  last_seen_epoch BIGINT NOT NULL,
  PRIMARY KEY (trip_id, stop_id)
);

CREATE TABLE IF NOT EXISTS rt_vehicle_positions (
  vehicle_id TEXT PRIMARY KEY,
  trip_id TEXT,
  route_id TEXT,
  lat DOUBLE PRECISION,
  lon DOUBLE PRECISION,
  bearing DOUBLE PRECISION,
  speed DOUBLE PRECISION,
  last_seen_epoch BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS rt_alerts (
  alert_id TEXT PRIMARY KEY,
  header_text TEXT,
  description_text TEXT,
  severity TEXT,
  effect TEXT,
  last_seen_epoch BIGINT NOT NULL
);
