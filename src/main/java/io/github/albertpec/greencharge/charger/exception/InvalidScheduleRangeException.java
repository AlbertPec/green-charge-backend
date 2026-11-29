package io.github.albertpec.greencharge.charger.exception;

import io.github.albertpec.greencharge.common.error.ApiException;
import org.springframework.http.HttpStatus;

/** The requested schedule time range is empty, reversed or too large. */
public class InvalidScheduleRangeException extends ApiException {

    public InvalidScheduleRangeException(String message) {
        super(HttpStatus.BAD_REQUEST, "INVALID_SCHEDULE_RANGE", message);
    }
}