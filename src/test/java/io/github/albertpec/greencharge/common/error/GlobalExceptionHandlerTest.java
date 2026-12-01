package io.github.albertpec.greencharge.common.error;

import io.github.albertpec.greencharge.energy.exception.InvalidWindowSizeException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-12-01T15:43:57Z"),
            ZoneOffset.UTC
    );
    private final GlobalExceptionHandler handler = new GlobalExceptionHandler(clock);

    @Test
    void handlesApiExceptionWithItsStatusAndCode() {
        ResponseEntity<ApiError> response =
                handler.handleApiException(new InvalidWindowSizeException(7));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo(400);
        assertThat(response.getBody().code()).isEqualTo("INVALID_WINDOW_SIZE");
        assertThat(response.getBody().message()).isEqualTo(
                "Charging window must be between 1 and 6 hours, got 7");
        assertThat(response.getBody().timestamp()).isNotNull();
    }

    @Test
    void handlesIllegalArgumentExceptionAsBadRequest() {
        ResponseEntity<ApiError> response =
                handler.handleIllegalArgumentException(new IllegalArgumentException("Invalid value"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("INVALID_ARGUMENT");
        assertThat(response.getBody().message()).isEqualTo("Invalid value");
    }

    @Test
    void handlesUnexpectedExceptionAsInternalServerError() {
        ResponseEntity<ApiError> response =
                handler.handleAllExceptions(new RuntimeException("failure"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo("INTERNAL_SERVER_ERROR");
        assertThat(response.getBody().message()).isEqualTo("Unexpected error occurred.");
    }
}
