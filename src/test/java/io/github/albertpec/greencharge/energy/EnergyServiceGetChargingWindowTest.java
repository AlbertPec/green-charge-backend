package io.github.albertpec.greencharge.energy;

import io.github.albertpec.greencharge.energy.client.CarbonIntensityClient;
import io.github.albertpec.greencharge.energy.client.dto.FuelShare;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import io.github.albertpec.greencharge.energy.client.dto.GenerationResponse;
import io.github.albertpec.greencharge.energy.domain.ChargingWindowCalculator;
import io.github.albertpec.greencharge.energy.domain.EnergyMixCalculator;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EnergyServiceGetChargingWindowTest {

    @Test
    void returnsTheBestRequestedChargingWindow() {
        EnergyProperties properties = new EnergyProperties();
        properties.setGreenSources(Set.of("solar", "wind"));

        LocalDateTime start = LocalDateTime.now().withSecond(0).withNano(0);
        List<GenerationDataEntry> data = List.of(
                entry(start, 10),
                entry(start.plusMinutes(30), 80),
                entry(start.plusMinutes(60), 70),
                entry(start.plusMinutes(90), 20)
        );
        CarbonIntensityClient client = mock(CarbonIntensityClient.class);
        when(client.getGeneration(any(), any())).thenReturn(new GenerationResponse(data));

        EnergyService service = new EnergyService(
                client,
                new ChargingWindowCalculator(properties),
                new EnergyMixCalculator(properties));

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
