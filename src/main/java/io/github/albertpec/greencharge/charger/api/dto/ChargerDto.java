package io.github.albertpec.greencharge.charger.api.dto;

import io.github.albertpec.greencharge.charger.persistence.Charger;

/** Charger in an API response. */
public record ChargerDto(Long id, String name, String location, int powerKw) {

    public static ChargerDto from(Charger charger) {
        return new ChargerDto(charger.getId(), charger.getName(), charger.getLocation(), charger.getPowerKw());
    }
}