package io.github.albertpec.greencharge.energy.client;

import io.github.albertpec.greencharge.energy.client.dto.GenerationResponse;

import java.time.LocalDateTime;

public interface CarbonIntensityClient {

    /**
     * Fetches half-hourly generation mix for the given range (both bounds are UTC).
     *
     * @throws io.github.albertpec.greencharge.energy.exception.ExternalServiceException
     *         when the API is unreachable, returns an error or an empty body
     */
    GenerationResponse getGeneration(LocalDateTime from, LocalDateTime to);
}
