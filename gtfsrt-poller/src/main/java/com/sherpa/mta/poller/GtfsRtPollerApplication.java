package com.sherpa.mta.poller;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class GtfsRtPollerApplication {
  public static void main(String[] args) {
    SpringApplication.run(GtfsRtPollerApplication.class, args);
  }
}
