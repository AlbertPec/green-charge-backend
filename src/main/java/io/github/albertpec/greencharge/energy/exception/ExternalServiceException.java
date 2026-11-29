package io.github.albertpec.greencharge.energy.exception;

import io.github.albertpec.greencharge.common.error.ApiException;
import org.springframework.http.HttpStatus;

public class ExternalServiceException extends ApiException {

    private static final String CODE = "EXTERNAL_SERVICE_ERROR";

    public ExternalServiceException(String message) {
        super(HttpStatus.BAD_GATEWAY, CODE, message);
    }

    public ExternalServiceException(String message, Throwable cause) {
        super(HttpStatus.BAD_GATEWAY, CODE, message, cause);
    }
}
