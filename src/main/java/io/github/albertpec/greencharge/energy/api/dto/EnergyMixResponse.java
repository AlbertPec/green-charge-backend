package io.github.albertpec.greencharge.energy.api.dto;

public record EnergyMixResponse(
        DailyEnergyMix today,
        DailyEnergyMix tomorrow,
        DailyEnergyMix afterTomorrow
) {
}
