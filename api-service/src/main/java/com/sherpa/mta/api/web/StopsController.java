package com.sherpa.mta.api.web;

import com.sherpa.mta.api.stops.StopRepository;
import com.sherpa.mta.api.stops.StopSearchResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/v1/stops")
public class StopsController {

    private final StopRepository repo;

    public StopsController(StopRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/search")
    public List<StopSearchResult> search(
            @RequestParam("q") String q,
            @RequestParam(value = "limit", defaultValue = "20") int limit
    ) {
        String trimmed = q == null ? "" : q.trim();
        if (trimmed.isEmpty()) return List.of();

        int safeLimit = Math.max(1, Math.min(limit, 50));
        return repo.searchByName(trimmed, safeLimit);
    }

    @GetMapping("/search-stations")
    public List<StopSearchResult> searchStations(@RequestParam("q") String q,
                                                 @RequestParam(value = "limit", defaultValue = "20") int limit) {
        String trimmed = q == null ? "" : q.trim();
        if (trimmed.isEmpty()) return List.of();
        int safeLimit = Math.max(1, Math.min(limit, 50));
        return repo.searchStationsByName(trimmed, safeLimit);
    }

    @GetMapping("/nearest")
    public List<StopSearchResult> nearest(@RequestParam double lat,
                                          @RequestParam double lon,
                                          @RequestParam(value = "limit", defaultValue = "5") int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 20));
        return repo.nearest(lat, lon, safeLimit);
    }






}
