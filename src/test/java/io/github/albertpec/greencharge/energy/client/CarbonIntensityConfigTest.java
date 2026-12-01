package io.github.albertpec.greencharge.energy.client;

import org.junit.jupiter.api.Test;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CarbonIntensityConfigTest {

    private final CarbonIntensityConfig config = new CarbonIntensityConfig();

    @Test
    void carbonRestClientIsCreatedWithConfiguredBaseUrl() {
        CarbonIntensityProperties properties = new CarbonIntensityProperties();
        properties.setBaseUrl("https://api.carbonintensity.org.uk");
        RestClient.Builder builder = mock(RestClient.Builder.class);
        RestClient restClient = mock(RestClient.class);
        when(builder.baseUrl(properties.getBaseUrl())).thenReturn(builder);
        when(builder.requestFactory(any(JdkClientHttpRequestFactory.class))).thenReturn(builder);
        when(builder.build()).thenReturn(restClient);

        RestClient result = config.carbonRestClient(builder, properties);

        assertThat(result).isSameAs(restClient);
        verify(builder).baseUrl("https://api.carbonintensity.org.uk");
        verify(builder).requestFactory(any(JdkClientHttpRequestFactory.class));
        verify(builder).build();
    }
}
