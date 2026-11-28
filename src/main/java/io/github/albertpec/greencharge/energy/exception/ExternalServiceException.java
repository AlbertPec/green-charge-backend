package io.github.albertpec.greencharge.energy.exception;

public class ExternalServiceException extends RuntimeException {
    public ExternalServiceException(String msg) {
        super("External service error: " + msg);
    }

    public ExternalServiceException(String msg, Throwable cause) {
        super("External service error: " + msg, cause);
    }
}
