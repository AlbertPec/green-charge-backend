package io.github.albertpec.greencharge.energy.api;

import io.github.albertpec.greencharge.energy.EnergyService;
import io.github.albertpec.greencharge.energy.api.dto.ChargingWindowResponse;
import io.github.albertpec.greencharge.energy.api.dto.EnergyMixResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/energy")
public class EnergyController {

    private final EnergyService service;

    public EnergyController(EnergyService service) {
        this.service = service;
    }

    @GetMapping("/energy-mix")
    public ResponseEntity<EnergyMixResponse> averageResources() {
        EnergyMixResponse mix = service.getEnergyMix();
        return ResponseEntity.ok(mix);
    }

    @GetMapping("/optimal-charging-window")
    public ResponseEntity<ChargingWindowResponse> chargingWindow(@RequestParam Integer windowHours) {
        ChargingWindowResponse chargingWindow = service.getChargingWindow(windowHours);
        return ResponseEntity.ok(chargingWindow);
    }

}
