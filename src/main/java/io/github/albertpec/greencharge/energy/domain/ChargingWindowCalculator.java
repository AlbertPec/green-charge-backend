package io.github.albertpec.greencharge.energy.domain;

import io.github.albertpec.greencharge.energy.EnergyProperties;
import io.github.albertpec.greencharge.energy.client.dto.FuelShare;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.IntStream;

@Component
@RequiredArgsConstructor
public class ChargingWindowCalculator {

    private final EnergyProperties energyProperties;

    public double calculateWindowScore(List<GenerationDataEntry> data, int start, int windowSize) {
        return data.subList(start, start + windowSize)
                .stream()
                .mapToDouble(this::getGenerationGreenFuelsShare)
                .average()
                .orElseThrow();
    }

    public int findBestWindowStartIndex(List<GenerationDataEntry> data, int windowSize) {
        double curSum = 0;
        for (int i = 0; i < windowSize; i++) {
            curSum += getGenerationGreenFuelsShare(data.get(i));
        }

        double bestSum = curSum;
        int bestIndex = 0;

        for (int i = 1; i <= data.size() - windowSize; i++) {
            // Moving the window
            curSum -= getGenerationGreenFuelsShare(data.get(i-1)); // removing last item from the window
            curSum += getGenerationGreenFuelsShare(data.get(i + windowSize - 1)); // adding new one to check next window

            if (curSum > bestSum) {
                bestSum = curSum;
                bestIndex = i;
            }
        }

        return bestIndex;
    }

    private double getGenerationGreenFuelsShare(GenerationDataEntry generation) {
        return generation.generationmix().stream()
                .filter(x -> this.energyProperties.isGreenSource(x.fuel()))
                .mapToDouble(FuelShare::perc)
                .sum();
    }
}
