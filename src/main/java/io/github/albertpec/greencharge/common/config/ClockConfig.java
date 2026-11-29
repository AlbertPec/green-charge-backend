package io.github.albertpec.greencharge.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
class ClockConfig {

    /** All application time is UTC. Inject this instead of calling now() directly. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
