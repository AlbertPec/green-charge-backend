package io.github.albertpec.greencharge.common.error;

import java.time.LocalDateTime;

/**
 * Error body returned by every failing endpoint.
 * {@code timestamp} is UTC; {@code code} is stable and meant for the frontend.
 */
public record ApiError(LocalDateTime timestamp, int status, String code, String message) {
}