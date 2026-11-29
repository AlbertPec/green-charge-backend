package io.github.albertpec.greencharge.charger.persistence;

/** Reservation status. Cancelled reservations are kept for history and free their time slot. */
public enum ReservationStatus {
    ACTIVE,
    CANCELLED
}