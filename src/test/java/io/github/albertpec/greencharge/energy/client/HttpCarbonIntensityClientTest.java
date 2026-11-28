package io.github.albertpec.greencharge.energy.client;

import io.github.albertpec.greencharge.energy.exception.ExternalServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class HttpCarbonIntensityClientTest {

    @Test
    void generationRequestKeepsTimestampColonsUnencoded() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.carbonintensity.org.uk");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(
                        "https://api.carbonintensity.org.uk/generation/2026-11-28T17:28Z/2026-11-30T17:28Z"))
                .andRespond(withSuccess("{\"data\":[]}", MediaType.APPLICATION_JSON));

        HttpCarbonIntensityClient client = new HttpCarbonIntensityClient(builder.build());

        assertNotNull(client.getGeneration(
                LocalDateTime.of(2026, 11, 28, 17, 28),
                LocalDateTime.of(2026, 11, 30, 17, 28)));
        server.verify();
    }

    @Test
    void preservesCauseWhenApiReturnsAnError() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.carbonintensity.org.uk");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(
                        "https://api.carbonintensity.org.uk/generation/2026-11-28T17:28Z/2026-11-30T17:28Z"))
                .andRespond(withServerError());

        HttpCarbonIntensityClient client = new HttpCarbonIntensityClient(builder.build());

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> client.getGeneration(
                        LocalDateTime.of(2026, 11, 28, 17, 28),
                        LocalDateTime.of(2026, 11, 30, 17, 28)));

        assertNotNull(exception.getCause());
        server.verify();
    }
}
