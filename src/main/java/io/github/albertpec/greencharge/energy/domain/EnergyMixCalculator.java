package io.github.albertpec.greencharge.energy.domain;

import io.github.albertpec.greencharge.energy.EnergyProperties;
import io.github.albertpec.greencharge.energy.client.dto.FuelShare;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class EnergyMixCalculator{

    private final EnergyProperties energyProperties;

    public double calculateAverageDailyGreenShare(List<GenerationDataEntry> data){
        return data.stream()
                .mapToDouble(x -> x.generationmix()
                        .stream()
                        .filter(y -> this.energyProperties.isGreenSource(y.fuel()))
                        .mapToDouble(FuelShare::perc)
                        .sum())
                .average()
                .orElse(0.0);
    }

    public List<FuelShare> calculateAverageFuelsShare(List<GenerationDataEntry> data){
        return data.stream()
                .flatMap(entry -> entry.generationmix().stream())
                .collect(Collectors.groupingBy(
                        FuelShare::fuel,
                        Collectors.averagingDouble(FuelShare::perc)
                ))
                .entrySet()
                .stream()
                .map(e -> new FuelShare(e.getKey(), e.getValue()))
                .toList();
    }

    public double calculateGreenShare(GenerationDataEntry entry){
        return entry.generationmix().stream()
                .filter(share -> this.energyProperties.isGreenSource(share.fuel()))
                .mapToDouble(FuelShare::perc)
                .sum();
    }

}
