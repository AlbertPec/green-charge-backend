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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChargingWindowCalculatorTest {

    private ChargingWindowCalculator calculator;

    @BeforeEach
    void setUp() {
        EnergyProperties properties = new EnergyProperties();
        properties.setGreenSources(Set.of("solar", "wind"));
        calculator = new ChargingWindowCalculator(properties);
    }

    @Test
    void calculatesAverageGreenShareAcrossWindow() {
        List<GenerationDataEntry> data = List.of(entry(10), entry(20), entry(30), entry(40));

        assertEquals(25.0, calculator.calculateWindowScore(data, 1, 2));
    }

    @Test
    void findsTheStartOfTheHighestGreenWindow() {
        List<GenerationDataEntry> data = List.of(entry(10), entry(80), entry(70), entry(20));

        assertEquals(1, calculator.findBestWindowStartIndex(data, 2));
    }

    @Test
    void bestWindowFitsInsideData() {
        List<GenerationDataEntry> data = List.of(entry(10), entry(20), entry(30));

        int windowSize = 2;
        int startIndex = calculator.findBestWindowStartIndex(data, windowSize);

        assertTrue(startIndex + windowSize <= data.size());
    }

    @Test
    void scoringWindowOutsideDataThrows() {
        List<GenerationDataEntry> data = List.of(entry(10), entry(20));

        assertThrows(
                IndexOutOfBoundsException.class,
                () -> calculator.calculateWindowScore(data, 1, 5));
    }

    @Test
    void ignoresNonGreenSourcesWhenScoringWindow() {
        GenerationDataEntry data = entry(
                new FuelShare("solar", 40),
                new FuelShare("coal", 50),
                new FuelShare("wind", 10));

        assertEquals(50.0, calculator.calculateWindowScore(List.of(data), 0, 1));
    }

    private static GenerationDataEntry entry(double greenPercentage) {
        return entry(
                new FuelShare("solar", greenPercentage),
                new FuelShare("coal", 100 - greenPercentage));
    }

    private static GenerationDataEntry entry(FuelShare... shares) {
        LocalDateTime from = LocalDateTime.now();
        return new GenerationDataEntry(from, from.plusMinutes(30), List.of(shares));
    }
}
