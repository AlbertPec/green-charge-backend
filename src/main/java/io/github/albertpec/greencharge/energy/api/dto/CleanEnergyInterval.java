package io.github.albertpec.greencharge.energy.api.dto;

import java.time.LocalDateTime;

public record CleanEnergyInterval(
        LocalDateTime from,
        LocalDateTime to,
        double cleanEnergyPercentage
) {
}
