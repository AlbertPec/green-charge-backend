package io.github.albertpec.greencharge.charger.exception;

import io.github.albertpec.greencharge.common.error.ApiException;
import org.springframework.http.HttpStatus;

/**
 * Thrown both when the reservation does not exist and when it belongs to another user,
 * so the API never reveals that someone else's reservation exists.
 */
public class ReservationNotFoundException extends ApiException {

    public ReservationNotFoundException(Long reservationId) {
        super(HttpStatus.NOT_FOUND, "RESERVATION_NOT_FOUND", "Reservation " + reservationId + " not found");
    }
}