package io.github.albertpec.greencharge.energy.api;

import io.github.albertpec.greencharge.energy.ChargingWindowService;
import io.github.albertpec.greencharge.energy.EnergyMixService;
import io.github.albertpec.greencharge.energy.ForecastService;
import io.github.albertpec.greencharge.energy.api.dto.ChargingWindowResponse;
import io.github.albertpec.greencharge.energy.api.dto.EnergyMixResponse;
import io.github.albertpec.greencharge.energy.api.dto.ForecastResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/energy")
@RequiredArgsConstructor
public class EnergyController {

    private final EnergyMixService energyMixService;
    private final ChargingWindowService chargingWindowService;
    private final ForecastService forecastService;

    @GetMapping("/mix")
    public ResponseEntity<EnergyMixResponse> averageResources() {
        EnergyMixResponse mix = energyMixService.getEnergyMix();
        return ResponseEntity.ok(mix);
    }

    @GetMapping("/optimal-charging-window")
    public ResponseEntity<ChargingWindowResponse> chargingWindow(@RequestParam Integer windowHours) {
        ChargingWindowResponse chargingWindow = chargingWindowService.getChargingWindow(windowHours);
        return ResponseEntity.ok(chargingWindow);
    }

    @GetMapping("/forecast")
    public ResponseEntity<ForecastResponse> forecast() {
        return ResponseEntity.ok(new ForecastResponse(forecastService.getForecast()));
    }

}
