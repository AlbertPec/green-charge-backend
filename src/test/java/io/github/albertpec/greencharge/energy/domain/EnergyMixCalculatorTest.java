package io.github.albertpec.greencharge.energy.domain;

import io.github.albertpec.greencharge.energy.EnergyProperties;
import io.github.albertpec.greencharge.energy.client.dto.FuelShare;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnergyMixCalculatorTest {

    private EnergyMixCalculator calculator;

    @BeforeEach
    void setUp() {
        EnergyProperties properties = new EnergyProperties();
        properties.setGreenSources(Set.of("solar", "wind", "hydro"));
        calculator = new EnergyMixCalculator(properties);
    }

    @Test
    void calculatesAverageDailyGreenShare() {
        List<GenerationDataEntry> data = List.of(
                entry(new FuelShare("solar", 20), new FuelShare("coal", 80)),
                entry(new FuelShare("solar", 40), new FuelShare("coal", 60)),
                entry(new FuelShare("solar", 60), new FuelShare("coal", 40)));

        assertEquals(40.0, calculator.calculateAverageDailyGreenShare(data));
    }

    @Test
    void returnsZeroGreenShareForEmptyData() {
        assertEquals(0.0, calculator.calculateAverageDailyGreenShare(List.of()));
    }

    @Test
    void excludesNonGreenFuelsFromGreenShare() {
        assertEquals(
                0.0,
                calculator.calculateAverageDailyGreenShare(
                        List.of(entry(new FuelShare("coal", 100)))));
    }

    @Test
    void calculatesGreenShareForGenerationEntry() {
        assertEquals(
                35.0,
                calculator.calculateGreenShare(entry(
                        new FuelShare("solar", 20),
                        new FuelShare("wind", 15),
                        new FuelShare("coal", 65))));
    }

    @Test
    void returnsZeroGreenShareWhenEntryHasNoGreenSources() {
        assertEquals(0.0, calculator.calculateGreenShare(entry()));
    }

    @Test
    void calculatesAverageShareForEachFuel() {
        List<GenerationDataEntry> data = List.of(
                entry(new FuelShare("solar", 20), new FuelShare("coal", 80)),
                entry(new FuelShare("solar", 40), new FuelShare("coal", 60)),
                entry(new FuelShare("solar", 60), new FuelShare("coal", 40)));

        List<FuelShare> result = calculator.calculateAverageFuelsShare(data);

        assertEquals(2, result.size());
        assertEquals(40.0, fuelShare(result, "solar").perc());
        assertEquals(60.0, fuelShare(result, "coal").perc());
    }

    @Test
    void returnsEmptyFuelSharesForEmptyData() {
        assertTrue(calculator.calculateAverageFuelsShare(List.of()).isEmpty());
    }

    @Test
    void calculatesAverageSharesForMultipleFuelTypes() {
        List<GenerationDataEntry> data = List.of(
                entry(new FuelShare("solar", 10), new FuelShare("wind", 20), new FuelShare("coal", 70)),
                entry(new FuelShare("solar", 30), new FuelShare("wind", 40), new FuelShare("coal", 30)));

        List<FuelShare> result = calculator.calculateAverageFuelsShare(data);

        assertEquals(3, result.size());
        assertEquals(20.0, fuelShare(result, "solar").perc());
        assertEquals(30.0, fuelShare(result, "wind").perc());
        assertEquals(50.0, fuelShare(result, "coal").perc());
    }

    private static GenerationDataEntry entry(FuelShare... shares) {
        LocalDateTime from = LocalDateTime.now();
        return new GenerationDataEntry(from, from.plusMinutes(30), List.of(shares));
    }

    private static FuelShare fuelShare(List<FuelShare> shares, String fuel) {
        return shares.stream()
                .filter(share -> share.fuel().equals(fuel))
                .findFirst()
                .orElseThrow();
    }
}
