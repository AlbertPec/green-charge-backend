package io.github.albertpec.greencharge.energy;

import io.github.albertpec.greencharge.energy.api.dto.ChargingWindowResponse;
import io.github.albertpec.greencharge.energy.client.CarbonIntensityClient;
import io.github.albertpec.greencharge.energy.client.dto.GenerationDataEntry;
import io.github.albertpec.greencharge.energy.domain.ChargingWindowCalculator;
import io.github.albertpec.greencharge.energy.exception.InvalidWindowSizeException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChargingWindowService {

    private final CarbonIntensityClient client;
    private final ChargingWindowCalculator chargingWindowCalculator;
    private final Clock clock;

    public ChargingWindowResponse getChargingWindow(int chargeHours){
        if (chargeHours <= 0 || chargeHours > 6){
            throw new InvalidWindowSizeException(chargeHours);
        }

        int chargeWindowLength = chargeHours * 2;
        LocalDateTime from = LocalDateTime.now(clock);
        List<GenerationDataEntry> data = this.client.getGeneration(
                from,
                from.plusHours(48)
        ).data();

        int windowStartIdx = this.chargingWindowCalculator.findBestWindowStartIndex(data, chargeWindowLength);
        double avgGreenEnergy = this.chargingWindowCalculator.calculateWindowScore(data,windowStartIdx,chargeWindowLength);

        return new ChargingWindowResponse(
                data.get(windowStartIdx).from(),
                data.get(windowStartIdx + chargeWindowLength - 1).to(),
                avgGreenEnergy
        );
    }
}
