package io.github.albertpec.greencharge.energy;

import io.github.albertpec.greencharge.energy.api.dto.CleanEnergyInterval;
import io.github.albertpec.greencharge.energy.client.CarbonIntensityClient;
import io.github.albertpec.greencharge.energy.client.dto.FuelShare;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import io.github.albertpec.greencharge.energy.client.dto.GenerationResponse;
import io.github.albertpec.greencharge.energy.domain.EnergyMixCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForecastServiceTest {

    private static final LocalDateTime NOW =
            LocalDateTime.ofInstant(Instant.parse("2026-12-01T15:43:57Z"), ZoneOffset.UTC);

    @Mock
    private CarbonIntensityClient client;
    @Mock
    private EnergyMixCalculator calculator;

    private ForecastService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-01T15:43:57Z"), ZoneOffset.UTC);
        service = new ForecastService(client, calculator, clock);
    }

    @Test
    void getForecastRequestsTheNext48HoursAndMapsGenerationData() {
        GenerationDataEntry first = entry(
                LocalDateTime.of(2026, 12, 1, 16, 0),
                LocalDateTime.of(2026, 12, 1, 16, 30),
                80.0);
        GenerationDataEntry second = entry(
                LocalDateTime.of(2026, 12, 1, 16, 30),
                LocalDateTime.of(2026, 12, 1, 17, 0),
                65.0);
        when(client.getGeneration(NOW, NOW.plusHours(48)))
                .thenReturn(new GenerationResponse(List.of(first, second)));
        when(calculator.calculateGreenShare(first)).thenReturn(80.0);
        when(calculator.calculateGreenShare(second)).thenReturn(65.0);

        List<CleanEnergyInterval> result = service.getForecast();

        assertThat(result).containsExactly(
                new CleanEnergyInterval(first.from(), first.to(), 80.0),
                new CleanEnergyInterval(second.from(), second.to(), 65.0));
        verify(client).getGeneration(NOW, NOW.plusHours(48));
        verify(calculator).calculateGreenShare(first);
        verify(calculator).calculateGreenShare(second);
    }

    @Test
    void getForecastReturnsEmptyListWhenNoGenerationDataExists() {
        when(client.getGeneration(NOW, NOW.plusHours(48)))
                .thenReturn(new GenerationResponse(List.of()));

        assertThat(service.getForecast()).isEmpty();
    }

    private static GenerationDataEntry entry(
            LocalDateTime from,
            LocalDateTime to,
            double greenPercentage) {
        return new GenerationDataEntry(
                from,
                to,
                List.of(
                        new FuelShare("solar", greenPercentage),
                        new FuelShare("coal", 100.0 - greenPercentage)));
    }
}
