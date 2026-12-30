package org.eventrelay.api;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class EventConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
