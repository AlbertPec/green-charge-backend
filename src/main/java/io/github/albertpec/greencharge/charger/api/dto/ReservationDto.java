package io.github.albertpec.greencharge.charger.api.dto;

import io.github.albertpec.greencharge.charger.persistence.Reservation;
import io.github.albertpec.greencharge.charger.persistence.ReservationStatus;

import java.time.LocalDateTime;

/** Reservation in an API response. All times are UTC, serialized without an offset. */
public record ReservationDto(
        Long id,
        Long chargerId,
        String chargerName,
        LocalDateTime startTime,
        LocalDateTime endTime,
        ReservationStatus status,
        LocalDateTime createdAt,
        LocalDateTime cancelledAt) {

    public static ReservationDto from(Reservation reservation) {
        return new ReservationDto(
                reservation.getId(),
                reservation.getCharger().getId(),
                reservation.getCharger().getName(),
                reservation.getStartTime(),
                reservation.getEndTime(),
                reservation.getStatus(),
                reservation.getCreatedAt(),
                reservation.getCancelledAt());
    }
}