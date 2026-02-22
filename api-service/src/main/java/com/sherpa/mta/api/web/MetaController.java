package com.sherpa.mta.api.web;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1/meta")
public class MetaController {

    private final JdbcClient jdbc;

    public MetaController(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/tables")
    public List<String> tables() {
        return jdbc.sql("""
        SELECT tablename
        FROM pg_catalog.pg_tables
        WHERE schemaname = 'public'
        ORDER BY tablename
        """).query(String.class).list();
    }

    @GetMapping("/counts")
    public Map<String, Object> counts() {
        Long stops = jdbc.sql("SELECT COUNT(*) FROM stops").query(Long.class).single();
        Long routes = jdbc.sql("SELECT COUNT(*) FROM routes").query(Long.class).single();
        Long trips = jdbc.sql("SELECT COUNT(*) FROM trips").query(Long.class).single();
        Long stopTimes = jdbc.sql("SELECT COUNT(*) FROM stop_times").query(Long.class).single();
        return Map.of("stops", stops, "routes", routes, "trips", trips, "stop_times", stopTimes);
    }
}
