package io.github.albertpec.greencharge.energy;

import io.github.albertpec.greencharge.energy.api.dto.DailyEnergyMix;
import io.github.albertpec.greencharge.energy.api.dto.EnergyMixResponse;
import io.github.albertpec.greencharge.energy.client.CarbonIntensityClient;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import io.github.albertpec.greencharge.energy.domain.EnergyMixCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EnergyMixService {

    private final CarbonIntensityClient client;
    private final EnergyMixCalculator energyMixCalculator;
    private final Clock clock;

    public EnergyMixResponse getEnergyMix(){
        LocalDate today = LocalDate.now(clock);
        LocalDateTime startDate = today.atStartOfDay();
        LocalDateTime endDate = today.atStartOfDay().plusDays(3);

        List<GenerationDataEntry> data = client.getGeneration(startDate, endDate).data();

        Map<LocalDate, List<GenerationDataEntry>> dataByDay = data.stream()
                .collect(Collectors.groupingBy(e -> e.from().toLocalDate()));

        DailyEnergyMix todayEnergy = this.buildDailyEnergyMixDto(today, dataByDay);
        DailyEnergyMix tomorrowEnergy = this.buildDailyEnergyMixDto(today.plusDays(1), dataByDay);
        DailyEnergyMix afterTomorrowEnergy = this.buildDailyEnergyMixDto(today.plusDays(2), dataByDay);

        return new EnergyMixResponse(todayEnergy, tomorrowEnergy, afterTomorrowEnergy);
    }

    private DailyEnergyMix buildDailyEnergyMixDto(LocalDate day,Map<LocalDate, List<GenerationDataEntry>> dataByDay) {

        List<GenerationDataEntry> dayData = dataByDay.getOrDefault(day, List.of());

        return new DailyEnergyMix(
                day,
                energyMixCalculator.calculateAverageFuelsShare(dayData),
                energyMixCalculator.calculateAverageDailyGreenShare(dayData)
        );
    }

}
