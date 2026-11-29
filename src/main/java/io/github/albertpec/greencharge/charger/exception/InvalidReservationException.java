package io.github.albertpec.greencharge.charger.exception;

import io.github.albertpec.greencharge.common.error.ApiException;
import org.springframework.http.HttpStatus;

/** A reservation request violates a business rule (duration, slot grid, start in the past). */
public class InvalidReservationException extends ApiException {

    public InvalidReservationException(String code, String message) {
        super(HttpStatus.BAD_REQUEST, code, message);
    }
}