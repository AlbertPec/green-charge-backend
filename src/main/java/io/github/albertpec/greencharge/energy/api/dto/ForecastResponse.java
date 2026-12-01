package io.github.albertpec.greencharge.energy.api.dto;

import java.util.List;

public record ForecastResponse(List<CleanEnergyInterval> forecast) {
}
