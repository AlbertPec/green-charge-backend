package io.github.albertpec.greencharge.energy.api.dto;

import io.github.albertpec.greencharge.energy.client.dto.FuelShare;

import java.time.LocalDate;
import java.util.List;

public record DailyEnergyMix(
        LocalDate date,
        List<FuelShare> avgFuelShare,
        double cleanEnergyPercentage
) {
}
