package io.github.albertpec.greencharge.energy;

import io.github.albertpec.greencharge.energy.client.CarbonIntensityClient;
import io.github.albertpec.greencharge.energy.client.dto.FuelShare;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import io.github.albertpec.greencharge.energy.client.dto.GenerationResponse;
import io.github.albertpec.greencharge.energy.domain.ChargingWindowCalculator;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChargingWindowServiceTest {

    @Test
    void returnsTheBestRequestedChargingWindow() {
        EnergyProperties properties = new EnergyProperties();
        properties.setGreenSources(Set.of("solar", "wind"));

        Clock clock = Clock.fixed(
                Instant.parse("2026-12-01T15:43:57Z"),
                ZoneOffset.UTC);
        LocalDateTime start = LocalDateTime.ofInstant(clock.instant(), clock.getZone())
                .withSecond(0)
                .withNano(0);
        List<GenerationDataEntry> data = List.of(
                entry(start, 10),
                entry(start.plusMinutes(30), 80),
                entry(start.plusMinutes(60), 70),
                entry(start.plusMinutes(90), 20)
        );
        CarbonIntensityClient client = mock(CarbonIntensityClient.class);
        when(client.getGeneration(any(), any())).thenReturn(new GenerationResponse(data));

        ChargingWindowService service = new ChargingWindowService(
                client,
                new ChargingWindowCalculator(properties),
                clock);

        var result = service.getChargingWindow(1);

        assertEquals(data.get(1).from(), result.windowDateTimeStart());
        assertEquals(data.get(2).to(), result.windowDateTimeEnd());
        assertEquals(75.0, result.avgCleanEnergyPercentage());
    }

    private static GenerationDataEntry entry(LocalDateTime time, double greenPercentage) {
        return new GenerationDataEntry(
                time,
                time.plusMinutes(30),
                List.of(
                        new FuelShare("solar", greenPercentage),
                        new FuelShare("coal", 100 - greenPercentage)));
    }
}
