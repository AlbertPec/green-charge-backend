package io.github.albertpec.greencharge.common.error;


import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Base class for exceptions that map to a specific HTTP response.
 * Each module defines its own subclasses; the global handler needs to know only this type.
 */
@Getter
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    protected ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    protected ApiException(HttpStatus status, String code, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
        this.code = code;
    }
}
