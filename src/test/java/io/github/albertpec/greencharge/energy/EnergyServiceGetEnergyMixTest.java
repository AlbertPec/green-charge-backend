package io.github.albertpec.greencharge.energy;

import io.github.albertpec.greencharge.energy.client.CarbonIntensityClient;
import io.github.albertpec.greencharge.energy.client.dto.FuelShare;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import io.github.albertpec.greencharge.energy.client.dto.GenerationResponse;
import io.github.albertpec.greencharge.energy.domain.ChargingWindowCalculator;
import io.github.albertpec.greencharge.energy.domain.EnergyMixCalculator;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EnergyServiceGetEnergyMixTest {

    @Test
    void computesDailyGreenEnergyMixForThreeDays() {
        LocalDate today = LocalDate.now();
        EnergyProperties properties = new EnergyProperties();
        properties.setGreenSources(Set.of("solar", "wind"));

        CarbonIntensityClient client = mock(CarbonIntensityClient.class);
        List<GenerationDataEntry> data = List.of(
                entry(today.atTime(1, 0), 20),
                entry(today.atTime(2, 0), 40),
                entry(today.plusDays(1).atTime(1, 0), 60),
                entry(today.plusDays(1).atTime(2, 0), 80),
                entry(today.plusDays(2).atTime(1, 0), 50),
                entry(today.plusDays(2).atTime(2, 0), 70)
        );
        when(client.getGeneration(any(), any())).thenReturn(new GenerationResponse(data));

        EnergyService service = new EnergyService(
                client,
                new ChargingWindowCalculator(properties),
                new EnergyMixCalculator(properties));

        var result = service.getEnergyMix();

        assertEquals(30.0, result.today().cleanEnergyPercentage());
        assertEquals(70.0, result.tomorrow().cleanEnergyPercentage());
        assertEquals(60.0, result.afterTomorrow().cleanEnergyPercentage());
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
