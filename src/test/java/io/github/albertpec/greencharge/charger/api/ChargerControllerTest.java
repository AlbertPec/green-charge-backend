package io.github.albertpec.greencharge.charger.api;

import io.github.albertpec.greencharge.charger.ChargerService;
import io.github.albertpec.greencharge.charger.persistence.Charger;
import io.github.albertpec.greencharge.charger.persistence.Reservation;
import io.github.albertpec.greencharge.common.error.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ChargerControllerTest {

    @Mock
    private ChargerService chargerService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ChargerController controller = new ChargerController(chargerService);
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-01T15:43:57Z"),
                ZoneOffset.UTC);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler(clock))
                .build();
    }

    @Test
    void listReturnsAllChargers() throws Exception {
        Charger first = charger(1L, "Alpha", "Berlin", 22);
        Charger second = charger(2L, "Beta", "Munich", 11);
        when(chargerService.findAll()).thenReturn(List.of(first, second));

        mockMvc.perform(get("/api/chargers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Alpha"))
                .andExpect(jsonPath("$[0].location").value("Berlin"))
                .andExpect(jsonPath("$[0].powerKw").value(22))
                .andExpect(jsonPath("$[1].id").value(2));

        verify(chargerService).findAll();
    }

    @Test
    void scheduleReturnsOccupiedSlotsAndMarksOwnReservation() throws Exception {
        UUID currentUser = UUID.fromString("11111111-1111-1111-1111-111111111111");
        UUID otherUser = UUID.fromString("22222222-2222-2222-2222-222222222222");
        LocalDateTime from = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime to = from.plusDays(1);
        Reservation own = reservation(
                currentUser,
                from.plusHours(1),
                from.plusHours(2));
        Reservation other = reservation(
                otherUser,
                from.plusHours(3),
                from.plusHours(5));
        when(chargerService.getSchedule(1L, from, to)).thenReturn(List.of(own, other));

        mockMvc.perform(get("/api/chargers/1/schedule")
                        .param("from", "2026-12-01T00:00:00")
                        .param("to", "2026-12-02T00:00:00")
                        .header("X-User-Id", currentUser.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].startTime").value("2026-12-01T01:00:00"))
                .andExpect(jsonPath("$[0].endTime").value("2026-12-01T02:00:00"))
                .andExpect(jsonPath("$[0].mine").value(true))
                .andExpect(jsonPath("$[1].mine").value(false));

        verify(chargerService).getSchedule(1L, from, to);
    }

    @Test
    void scheduleMarksReservationsAsNotMineWhenUserHeaderIsMissing() throws Exception {
        LocalDateTime from = LocalDateTime.of(2026, 12, 1, 0, 0);
        LocalDateTime to = from.plusHours(6);
        Reservation reservation = reservation(
                from,
                from.plusHours(1));
        when(chargerService.getSchedule(1L, from, to))
                .thenReturn(List.of(reservation));

        mockMvc.perform(get("/api/chargers/1/schedule")
                        .param("from", "2026-12-01T00:00:00")
                        .param("to", "2026-12-01T06:00:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].mine").value(false));
    }

    @Test
    void scheduleRequiresFromAndToParameters() throws Exception {
        mockMvc.perform(get("/api/chargers/1/schedule"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void scheduleRejectsMalformedDateParameters() throws Exception {
        mockMvc.perform(get("/api/chargers/1/schedule")
                        .param("from", "not-a-date")
                        .param("to", "2026-12-02T00:00:00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message")
                        .value("Request contains invalid or malformed data"));
    }

    private static Charger charger(Long id, String name, String location, int powerKw) {
        Charger charger = org.mockito.Mockito.mock(Charger.class);
        when(charger.getId()).thenReturn(id);
        when(charger.getName()).thenReturn(name);
        when(charger.getLocation()).thenReturn(location);
        when(charger.getPowerKw()).thenReturn(powerKw);
        return charger;
    }

    private static Reservation reservation(UUID userId, LocalDateTime start, LocalDateTime end) {
        Reservation reservation = org.mockito.Mockito.mock(Reservation.class);
        when(reservation.getUserId()).thenReturn(userId);
        when(reservation.getStartTime()).thenReturn(start);
        when(reservation.getEndTime()).thenReturn(end);
        return reservation;
    }

    private static Reservation reservation(LocalDateTime start, LocalDateTime end) {
        Reservation reservation = org.mockito.Mockito.mock(Reservation.class);
        when(reservation.getStartTime()).thenReturn(start);
        when(reservation.getEndTime()).thenReturn(end);
        return reservation;
    }
}
