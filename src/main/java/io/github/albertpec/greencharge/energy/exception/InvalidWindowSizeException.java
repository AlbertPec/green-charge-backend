package io.github.albertpec.greencharge.energy.exception;

import io.github.albertpec.greencharge.common.error.ApiException;
import org.springframework.http.HttpStatus;

public class InvalidWindowSizeException extends ApiException {

    public InvalidWindowSizeException(int hours) {
        super(HttpStatus.BAD_REQUEST, "INVALID_WINDOW_SIZE",
                "Charging window must be between 1 and 6 hours, got " + hours);
    }
}