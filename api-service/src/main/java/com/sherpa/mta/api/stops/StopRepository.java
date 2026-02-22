package com.sherpa.mta.api.stops;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class StopRepository {

    private final JdbcClient jdbc;

    public StopRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<StopSearchResult> searchByName(String q, int limit) {
        String like = "%" + q.toLowerCase() + "%";

        return jdbc.sql("""
                        SELECT stop_id, stop_name, stop_lat, stop_lon
                        FROM stops
                        WHERE LOWER(stop_name) LIKE :q
                        ORDER BY stop_name
                        LIMIT :limit
                        """)
                .param("q", like)
                .param("limit", limit)
                .query(StopSearchResult.class)
                .list();
    }

    public List<StopSearchResult> searchStationsByName(String q, int limit) {
        String like = "%" + q.toLowerCase() + "%";

        return jdbc.sql("""
                        SELECT stop_id, stop_name, stop_lat, stop_lon
                        FROM stops
                        WHERE LOWER(stop_name) LIKE :q
                          AND COALESCE(location_type, 0) = 1
                        ORDER BY stop_name
                        LIMIT :limit
                        """)
                .param("q", like)
                .param("limit", limit)
                .query(StopSearchResult.class)
                .list();
    }

    public List<StopSearchResult> nearest(double lat, double lon, int limit) {
        return jdbc.sql("""
                        SELECT stop_id, stop_name, stop_lat, stop_lon
                        FROM stops
                        ORDER BY geom <-> ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography
                        LIMIT :limit
                        """)
                .param("lat", lat)
                .param("lon", lon)
                .param("limit", limit)
                .query(StopSearchResult.class)
                .list();
    }

}
