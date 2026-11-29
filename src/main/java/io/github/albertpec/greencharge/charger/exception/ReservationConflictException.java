package io.github.albertpec.greencharge.charger.exception;

import io.github.albertpec.greencharge.common.error.ApiException;
import org.springframework.http.HttpStatus;

/** The request is valid, but conflicts with the current state (HTTP 409). */
public class ReservationConflictException extends ApiException {

    private ReservationConflictException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }

    /** The charger is already reserved (fully or partly) in the requested time. */
    public static ReservationConflictException overlap() {
        return new ReservationConflictException("RESERVATION_OVERLAP",
                "The charger is already reserved in the selected time");
    }

    /** Reservations that have already started cannot be cancelled. */
    public static ReservationConflictException notCancellable() {
        return new ReservationConflictException("RESERVATION_NOT_CANCELLABLE",
                "A reservation that has already started cannot be cancelled");
    }
}