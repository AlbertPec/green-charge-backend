package io.github.albertpec.greencharge.energy;

import io.github.albertpec.greencharge.energy.api.dto.CleanEnergyInterval;
import io.github.albertpec.greencharge.energy.client.CarbonIntensityClient;
import io.github.albertpec.greencharge.energy.domain.EnergyMixCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ForecastService {

    private static final int HORIZON_HOURS = 48;

    private final CarbonIntensityClient client;
    private final EnergyMixCalculator calculator;
    private final Clock clock;

    public List<CleanEnergyInterval> getForecast() {
        LocalDateTime from = LocalDateTime.now(clock);
        return client.getGeneration(from, from.plusHours(HORIZON_HOURS)).data().stream()
                .map(e -> new CleanEnergyInterval(e.from(), e.to(), calculator.calculateGreenShare(e)))
                .toList();
    }
}
