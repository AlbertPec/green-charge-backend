package io.github.albertpec.greencharge.charger;

import io.github.albertpec.greencharge.charger.domain.ReservationRules;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(ReservationProperties.class)
class ChargerConfig {

    /** The domain class stays free of Spring; the bean is assembled here. */
    @Bean
    ReservationRules reservationRules(ReservationProperties properties) {
        return new ReservationRules(properties.slotMinutes());
    }
}