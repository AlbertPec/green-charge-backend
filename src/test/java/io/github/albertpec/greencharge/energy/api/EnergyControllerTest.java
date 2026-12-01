package io.github.albertpec.greencharge.energy.api;

import io.github.albertpec.greencharge.common.error.GlobalExceptionHandler;
import io.github.albertpec.greencharge.energy.ChargingWindowService;
import io.github.albertpec.greencharge.energy.EnergyMixService;
import io.github.albertpec.greencharge.energy.ForecastService;
import io.github.albertpec.greencharge.energy.api.dto.ChargingWindowResponse;
import io.github.albertpec.greencharge.energy.api.dto.CleanEnergyInterval;
import io.github.albertpec.greencharge.energy.api.dto.DailyEnergyMix;
import io.github.albertpec.greencharge.energy.api.dto.EnergyMixResponse;
import io.github.albertpec.greencharge.energy.client.dto.FuelShare;
import io.github.albertpec.greencharge.energy.exception.InvalidWindowSizeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class EnergyControllerTest {

    @Mock
    private EnergyMixService energyMixService;
    @Mock
    private ChargingWindowService chargingWindowService;
    @Mock
    private ForecastService forecastService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        EnergyController controller = new EnergyController(
                energyMixService,
                chargingWindowService,
                forecastService);
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-01T15:43:57Z"),
                ZoneOffset.UTC);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler(clock))
                .build();
    }

    @Test
    void getMixReturnsEnergyMixResponse() throws Exception {
        EnergyMixResponse response = new EnergyMixResponse(
                new DailyEnergyMix(
                        LocalDate.of(2026, 12, 1),
                        List.of(new FuelShare("solar", 60.0)),
                        60.0),
                new DailyEnergyMix(
                        LocalDate.of(2026, 12, 2),
                        List.of(new FuelShare("wind", 70.0)),
                        70.0),
                new DailyEnergyMix(
                        LocalDate.of(2026, 12, 3),
                        List.of(new FuelShare("solar", 55.0)),
                        55.0));
        when(energyMixService.getEnergyMix()).thenReturn(response);

        mockMvc.perform(get("/energy/mix"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.today.date").value("2026-12-01"))
                .andExpect(jsonPath("$.today.cleanEnergyPercentage").value(60.0))
                .andExpect(jsonPath("$.tomorrow.cleanEnergyPercentage").value(70.0))
                .andExpect(jsonPath("$.afterTomorrow.cleanEnergyPercentage").value(55.0));

        verify(energyMixService).getEnergyMix();
    }

    @Test
    void getOptimalChargingWindowDelegatesWindowHoursAndReturnsResponse() throws Exception {
        ChargingWindowResponse response = new ChargingWindowResponse(
                LocalDateTime.of(2026, 12, 1, 12, 0),
                LocalDateTime.of(2026, 12, 1, 13, 30),
                82.5);
        when(chargingWindowService.getChargingWindow(3)).thenReturn(response);

        mockMvc.perform(get("/energy/optimal-charging-window")
                        .param("windowHours", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.windowDateTimeStart").value("2026-12-01T12:00:00"))
                .andExpect(jsonPath("$.windowDateTimeEnd").value("2026-12-01T13:30:00"))
                .andExpect(jsonPath("$.avgCleanEnergyPercentage").value(82.5));

        verify(chargingWindowService).getChargingWindow(3);
    }

    @Test
    void getForecastReturnsCleanEnergyIntervals() throws Exception {
        List<CleanEnergyInterval> forecast = List.of(
                new CleanEnergyInterval(
                        LocalDateTime.of(2026, 12, 1, 12, 0),
                        LocalDateTime.of(2026, 12, 1, 12, 30),
                        80.0),
                new CleanEnergyInterval(
                        LocalDateTime.of(2026, 12, 1, 12, 30),
                        LocalDateTime.of(2026, 12, 1, 13, 0),
                        65.0));
        when(forecastService.getForecast()).thenReturn(forecast);

        mockMvc.perform(get("/energy/forecast"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.forecast").isArray())
                .andExpect(jsonPath("$.forecast.length()").value(2))
                .andExpect(jsonPath("$.forecast[0].from").value("2026-12-01T12:00:00"))
                .andExpect(jsonPath("$.forecast[0].cleanEnergyPercentage").value(80.0))
                .andExpect(jsonPath("$.forecast[1].to").value("2026-12-01T13:00:00"));

        verify(forecastService).getForecast();
    }

    @Test
    void getOptimalChargingWindowRequiresWindowHours() throws Exception {
        mockMvc.perform(get("/energy/optimal-charging-window"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Missing required parameter: windowHours"));
    }

    @Test
    void getOptimalChargingWindowRejectsMalformedWindowHours() throws Exception {
        mockMvc.perform(get("/energy/optimal-charging-window")
                        .param("windowHours", "three"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Request contains invalid or malformed data"));
    }

    @Test
    void getOptimalChargingWindowMapsInvalidWindowSizeToBadRequest() throws Exception {
        when(chargingWindowService.getChargingWindow(7))
                .thenThrow(new InvalidWindowSizeException(7));

        mockMvc.perform(get("/energy/optimal-charging-window")
                        .param("windowHours", "7"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_WINDOW_SIZE"))
                .andExpect(jsonPath("$.message")
                        .value("Charging window must be between 1 and 6 hours, got 7"));
    }
}
