package com.sherpa.mta.api.stops;

public record StopSearchResult(
        String stopId,

        String stopName,
        double stopLat,
        double stopLon
) {}
