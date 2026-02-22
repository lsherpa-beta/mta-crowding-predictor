package com.sherpa.mta.poller;

import com.google.transit.realtime.GtfsRealtime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Instant;

@Component
public class GtfsRtPollJob {

    private final RestClient rest;
    private final StringRedisTemplate redis;
    private final String apiKey;
    private final String feedUrl;

    public GtfsRtPollJob(
            RestClient.Builder restBuilder,
            StringRedisTemplate redis,
            @Value("${app.mta.apiKey:${MTA_API_KEY:}}") String apiKey,
            @Value("${app.mta.feedUrl:${MTA_FEED_URL:}}") String feedUrl
    ) {
        this.rest = restBuilder.build();
        this.redis = redis;
        this.apiKey = apiKey;
        this.feedUrl = feedUrl;
    }

    @Scheduled(fixedDelayString = "${app.pollSeconds:15}000")
    public void pollOnce() {
        System.out.println("[gtfsrt-poller] tick=" + Instant.now()
                + " feedUrl=" + (feedUrl == null ? "null" : (feedUrl.isBlank() ? "(blank)" : "set"))
                + " apiKey=" + (apiKey == null ? "null" : (apiKey.isBlank() ? "(blank)" : "set")));

        if (feedUrl == null || feedUrl.isBlank()) {
            System.out.println("[gtfsrt-poller] feedUrl missing. Set app.mta.feedUrl or MTA_FEED_URL");
            return;
        }
        if (apiKey == null || apiKey.isBlank()) {
            System.out.println("[gtfsrt-poller] apiKey missing. Set app.mta.apiKey or MTA_API_KEY");
            return;
        }

        try {
            byte[] bytes = rest.get()
                    .uri(feedUrl)
                    .header("x-api-key", apiKey)
                    .retrieve()
                    .body(byte[].class);

            if (bytes == null || bytes.length == 0) {
                System.out.println("[gtfsrt-poller] empty response");
                return;
            }

            GtfsRealtime.FeedMessage msg = GtfsRealtime.FeedMessage.parseFrom(bytes);

            // Store a small, verifiable footprint first
            redis.opsForValue().set("mta:gtfsrt:trip_updates:latest:ts", Instant.now().toString());
            redis.opsForValue().set("mta:gtfsrt:trip_updates:latest:entities", String.valueOf(msg.getEntityCount()));

            // Optional: store raw bytes as Base64 if you want (string only), later we’ll store bytes properly
            System.out.println("[gtfsrt-poller] polled entities=" + msg.getEntityCount());

        } catch (Exception e) {
            System.out.println("[gtfsrt-poller] poll failed: " + e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }
}
