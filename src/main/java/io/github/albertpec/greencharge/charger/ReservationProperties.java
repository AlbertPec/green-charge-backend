package io.github.albertpec.greencharge.charger;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Reservation settings from application.yml:
 * <pre>
 * reservation:
 *   slot-minutes: 30
 * </pre>
 */
@ConfigurationProperties(prefix = "reservation")
@Validated
public record ReservationProperties(@DefaultValue("30") @Min(1) @Max(60) int slotMinutes) {
}