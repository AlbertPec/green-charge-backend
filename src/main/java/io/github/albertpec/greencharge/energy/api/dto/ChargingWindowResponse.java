package io.github.albertpec.greencharge.energy.api.dto;

import java.time.LocalDateTime;

public record ChargingWindowResponse(
        LocalDateTime windowDateTimeStart,
        LocalDateTime windowDateTimeEnd,
        double avgCleanEnergyPercentage
) {
}

