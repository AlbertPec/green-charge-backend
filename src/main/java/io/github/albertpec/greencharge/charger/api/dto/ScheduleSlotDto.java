package io.github.albertpec.greencharge.charger.api.dto;

import io.github.albertpec.greencharge.charger.persistence.Reservation;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * An occupied time slot of a charger (UTC). Deliberately carries no user identity:
 * {@code mine} only tells the caller whether the slot is their own reservation.
 */
public record ScheduleSlotDto(LocalDateTime startTime, LocalDateTime endTime, boolean mine) {

    /** @param currentUser the caller's id, or null when the caller did not identify themselves */
    public static ScheduleSlotDto from(Reservation reservation, UUID currentUser) {
        boolean mine = currentUser != null && currentUser.equals(reservation.getUserId());
        return new ScheduleSlotDto(reservation.getStartTime(), reservation.getEndTime(), mine);
    }
}