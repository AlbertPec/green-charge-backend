package io.github.albertpec.greencharge.energy.client;

import io.github.albertpec.greencharge.common.utils.DateTimeUtil;
import io.github.albertpec.greencharge.energy.exception.ExternalServiceException;
import io.github.albertpec.greencharge.energy.client.dto.GenerationResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.LocalDateTime;

@Component
@Slf4j
class HttpCarbonIntensityClient implements CarbonIntensityClient {

    private final RestClient restClient;

    HttpCarbonIntensityClient(RestClient carbonRestClient) {
        this.restClient = carbonRestClient;
    }

    @Override
    public GenerationResponse getGeneration(LocalDateTime from, LocalDateTime to) {
        try {
            GenerationResponse response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/generation/"
                                    + DateTimeUtil.toUtcIsoString(from)
                                    + "/"
                                    + DateTimeUtil.toUtcIsoString(to))
                            .build())
                    .retrieve()
                    .body(GenerationResponse.class);

            if (response == null) {
                throw new ExternalServiceException("Carbon Intensity API returned an empty response");
            }
            return response;
        } catch (RestClientException e) {
            log.warn("Carbon Intensity API call failed: {}", e.getMessage());
            throw new ExternalServiceException("Carbon Intensity API is unavailable", e);
        }
    }
}