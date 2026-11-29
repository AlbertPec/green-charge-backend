package io.github.albertpec.greencharge.charger.api;

import io.github.albertpec.greencharge.charger.ChargerService;
import io.github.albertpec.greencharge.charger.api.dto.ChargerDto;
import io.github.albertpec.greencharge.charger.api.dto.ScheduleSlotDto;
import io.github.albertpec.greencharge.common.web.ApiHeaders;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/chargers")
@RequiredArgsConstructor
public class ChargerController {

    private final ChargerService chargerService;

    @GetMapping
    public List<ChargerDto> list() {
        return chargerService.findAll().stream().map(ChargerDto::from).toList();
    }

    /**
     * Occupied slots of the charger in [from, to), UTC, without offset (e.g. 2026-11-28T00:00:00).
     * The user header is optional: without it every slot has {@code mine = false}.
     */
    @GetMapping("/{id}/schedule")
    public List<ScheduleSlotDto> schedule(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestHeader(name = ApiHeaders.USER_ID, required = false) UUID userId) {
        return chargerService.getSchedule(id, from, to).stream()
                .map(reservation -> ScheduleSlotDto.from(reservation, userId))
                .toList();
    }
}