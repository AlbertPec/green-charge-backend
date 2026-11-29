package io.github.albertpec.greencharge.charger.api.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

/**
 * Request to create a reservation.
 * {@code startTime} is UTC, sent without an offset (e.g. 2026-11-29T14:30:00).
 * Business rules (30-minute grid, 1-6 hours, not in the past) are checked by the service,
 * which reports them with specific error codes; here we only require that fields are present.
 */
public record CreateReservationRequestDto(
        @NotNull Long chargerId,
        @NotNull LocalDateTime startTime,
        @NotNull Integer durationHours) {
}