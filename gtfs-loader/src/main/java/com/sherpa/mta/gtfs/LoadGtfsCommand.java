
package com.sherpa.mta.gtfs;

import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

@Component
public class LoadGtfsCommand implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final String gtfsZipPath;

    public LoadGtfsCommand(JdbcTemplate jdbc, @Value("${app.gtfsZipPath:}") String gtfsZipPath) {
        this.jdbc = jdbc;
        this.gtfsZipPath = gtfsZipPath;
    }

    @Override
    public void run(String... args) throws Exception {
        if (gtfsZipPath == null || gtfsZipPath.isBlank()) {
            System.out.println("app.gtfsZipPath is empty. Run with:");
            System.out.println("  ./gradlew :gtfs-loader:bootRun --args='--app.gtfsZipPath=C:/path/to/gtfs_subway.zip'");
            return;
        }

        File zip = new File(gtfsZipPath);
        if (!zip.exists()) {
            System.out.println("GTFS zip not found: " + zip.getAbsolutePath());
            return;
        }

        System.out.println("Loading GTFS from: " + zip.getAbsolutePath());

        truncateStaticTables();

        try (ZipFile zipFile = new ZipFile(zip)) {
            loadStops(zipFile);
            loadRoutes(zipFile);
            loadTrips(zipFile);
            loadStopTimes(zipFile);
        }

        // Set PostGIS geom after stops loaded
        jdbc.execute("""
      UPDATE stops
      SET geom = ST_SetSRID(ST_MakePoint(stop_lon, stop_lat), 4326)::geography
      WHERE geom IS NULL
      """);

        System.out.println("GTFS load complete ✅");
    }

    private void truncateStaticTables() {
        // Truncate in a single statement so Postgres can resolve FK dependencies safely
        jdbc.execute("TRUNCATE TABLE stop_times, trips, routes, stops RESTART IDENTITY");
    }

    private void loadStops(ZipFile zipFile) throws Exception {
        System.out.println("Loading stops.txt ...");
        List<Map<String, String>> rows = readCsv(zipFile, "stops.txt");

        jdbc.batchUpdate("""
                        INSERT INTO stops(stop_id, stop_name, stop_lat, stop_lon, location_type, parent_station)
                        VALUES (?, ?, ?, ?, ?, ?)
                              """,
                rows,
                1000,
                (ps, row) -> {
                    ps.setString(1, row.get("stop_id"));
                    ps.setString(2, row.getOrDefault("stop_name", ""));
                    ps.setDouble(3, Double.parseDouble(row.get("stop_lat")));
                    ps.setDouble(4, Double.parseDouble(row.get("stop_lon")));
                    ps.setObject(5, parseIntOrNull(row.get("location_type")));
                    ps.setString(6, row.get("parent_station"));
                }
        );

        System.out.println("stops loaded: " + rows.size());
    }

    private void loadRoutes(ZipFile zipFile) throws Exception {
        System.out.println("Loading routes.txt ...");
        List<Map<String, String>> rows = readCsv(zipFile, "routes.txt");

        jdbc.batchUpdate("""
      INSERT INTO routes(route_id, route_short_name, route_long_name, route_type)
      VALUES (?, ?, ?, ?)
      """,
                rows,
                1000,
                (ps, row) -> {
                    ps.setString(1, row.get("route_id"));
                    ps.setString(2, row.get("route_short_name"));
                    ps.setString(3, row.get("route_long_name"));
                    ps.setObject(4, parseIntOrNull(row.get("route_type")));
                }
        );

        System.out.println("routes loaded: " + rows.size());
    }

    private void loadTrips(ZipFile zipFile) throws Exception {
        System.out.println("Loading trips.txt ...");
        List<Map<String, String>> rows = readCsv(zipFile, "trips.txt");

        jdbc.batchUpdate("""
      INSERT INTO trips(trip_id, route_id, service_id, direction_id, shape_id)
      VALUES (?, ?, ?, ?, ?)
      """,
                rows,
                2000,
                (ps, row) -> {
                    ps.setString(1, row.get("trip_id"));
                    ps.setString(2, row.get("route_id"));
                    ps.setString(3, row.get("service_id"));
                    ps.setObject(4, parseIntOrNull(row.get("direction_id")));
                    ps.setString(5, row.get("shape_id"));
                }
        );

        System.out.println("trips loaded: " + rows.size());
    }

    private void loadStopTimes(ZipFile zipFile) throws Exception {
        System.out.println("Loading stop_times.txt (can be large) ...");

        try (BufferedReader br = new BufferedReader(new InputStreamReader(openZipEntry(zipFile, "stop_times.txt"), StandardCharsets.UTF_8));
             CSVReader reader = new CSVReaderBuilder(br).withSkipLines(0).build()) {

            String[] header = reader.readNext();
            if (header == null) throw new IllegalStateException("stop_times.txt is empty");

            Map<String, Integer> idx = indexMap(header);

            List<Object[]> batch = new ArrayList<>(5000);
            String[] line;
            long count = 0;

            while ((line = reader.readNext()) != null) {
                String tripId = get(line, idx, "trip_id");
                String stopId = get(line, idx, "stop_id");
                Integer stopSeq = parseIntOrNull(get(line, idx, "stop_sequence"));
                String arr = get(line, idx, "arrival_time");
                String dep = get(line, idx, "departure_time");

                if (tripId == null || stopId == null || stopSeq == null) continue;

                batch.add(new Object[]{tripId, stopId, stopSeq, arr, dep});
                count++;

                if (batch.size() >= 5000) {
                    jdbc.batchUpdate("""
            INSERT INTO stop_times(trip_id, stop_id, stop_sequence, arrival_time, departure_time)
            VALUES (?, ?, ?, ?, ?)
            """, batch);
                    batch.clear();

                    if (count % 50000 == 0) System.out.println("stop_times processed: " + count);
                }
            }

            if (!batch.isEmpty()) {
                jdbc.batchUpdate("""
          INSERT INTO stop_times(trip_id, stop_id, stop_sequence, arrival_time, departure_time)
          VALUES (?, ?, ?, ?, ?)
          """, batch);
            }

            System.out.println("stop_times loaded: " + count);
        }
    }

    private List<Map<String, String>> readCsv(ZipFile zipFile, String entryName) throws Exception {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(openZipEntry(zipFile, entryName), StandardCharsets.UTF_8));
             CSVReader reader = new CSVReaderBuilder(br).withSkipLines(0).build()) {

            String[] header = reader.readNext();
            if (header == null) throw new IllegalStateException(entryName + " is empty");

            List<Map<String, String>> rows = new ArrayList<>();
            String[] line;

            while ((line = reader.readNext()) != null) {
                Map<String, String> m = new HashMap<>();
                for (int i = 0; i < header.length && i < line.length; i++) {
                    m.put(header[i], line[i]);
                }
                rows.add(m);
            }

            return rows;
        }
    }

    private InputStream openZipEntry(ZipFile zipFile, String entryName) throws Exception {
        ZipEntry entry = zipFile.getEntry(entryName);
        if (entry == null) throw new IllegalStateException("Missing " + entryName + " in zip");
        return zipFile.getInputStream(entry);
    }

    private Map<String, Integer> indexMap(String[] header) {
        Map<String, Integer> m = new HashMap<>();
        for (int i = 0; i < header.length; i++) m.put(header[i], i);
        return m;
    }

    private String get(String[] line, Map<String, Integer> idx, String col) {
        Integer i = idx.get(col);
        if (i == null || i < 0 || i >= line.length) return null;
        String v = line[i];
        return (v == null || v.isBlank()) ? null : v;
    }

    private Integer parseIntOrNull(String s) {
        if (s == null || s.isBlank()) return null;
        try { return Integer.parseInt(s.trim()); } catch (Exception e) { return null; }
    }
}

