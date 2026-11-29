package io.github.albertpec.greencharge.charger.domain;

import io.github.albertpec.greencharge.charger.exception.InvalidReservationException;

import java.time.LocalDateTime;

/**
 * Business rules for a reservation request. Pure logic: no Spring, no database, no clock.
 * "Now" is passed in, so the rules are trivial to test. All times are UTC.
 *
 * <ul>
 *   <li>duration: 1 to 6 full hours,</li>
 *   <li>start: on the slot grid (minutes divisible by slotMinutes, seconds and nanos zero),</li>
 *   <li>start: not in the past (a start equal to "now" is allowed).</li>
 * </ul>
 *
 * Checks run in this order, so a request that breaks several rules reports the first one.
 * Overlap with other reservations is NOT checked here; that needs the database.
 */
public class ReservationRules {

    public static final int MIN_DURATION_HOURS = 1;
    public static final int MAX_DURATION_HOURS = 6;

    private final int slotMinutes;

    public ReservationRules(int slotMinutes) {
        if (slotMinutes <= 0 || 60 % slotMinutes != 0) {
            throw new IllegalArgumentException(
                    "slotMinutes must be a positive divisor of 60, got " + slotMinutes);
        }
        this.slotMinutes = slotMinutes;
    }

    /**
     * Validates the request and returns the end time of the reservation.
     *
     * @throws InvalidReservationException with code INVALID_DURATION, START_NOT_ON_SLOT_BOUNDARY
     *                                     or START_IN_PAST
     */
    public LocalDateTime validateAndGetEnd(LocalDateTime start, int durationHours, LocalDateTime now) {
        if (durationHours < MIN_DURATION_HOURS || durationHours > MAX_DURATION_HOURS) {
            throw new InvalidReservationException("INVALID_DURATION",
                    "Reservation must last between " + MIN_DURATION_HOURS + " and "
                            + MAX_DURATION_HOURS + " full hours, got " + durationHours);
        }
        if (!isOnSlotBoundary(start)) {
            throw new InvalidReservationException("START_NOT_ON_SLOT_BOUNDARY",
                    "Start time must fall on a " + slotMinutes + "-minute boundary");
        }
        if (start.isBefore(now)) {
            throw new InvalidReservationException("START_IN_PAST",
                    "Reservation cannot start in the past");
        }
        return start.plusHours(durationHours);
    }

    private boolean isOnSlotBoundary(LocalDateTime time) {
        return time.getMinute() % slotMinutes == 0
                && time.getSecond() == 0
                && time.getNano() == 0;
    }
}