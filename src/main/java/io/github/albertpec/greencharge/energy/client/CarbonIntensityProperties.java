package io.github.albertpec.greencharge.energy.client;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "carbon-intensity.api")
@Getter
@Setter
public class CarbonIntensityProperties {
    private String baseUrl;
}
