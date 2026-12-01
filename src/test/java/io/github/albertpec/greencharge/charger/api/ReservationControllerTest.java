package io.github.albertpec.greencharge.charger.api;

import io.github.albertpec.greencharge.charger.ReservationService;
import io.github.albertpec.greencharge.charger.exception.ReservationConflictException;
import io.github.albertpec.greencharge.charger.exception.ReservationNotFoundException;
import io.github.albertpec.greencharge.charger.persistence.Charger;
import io.github.albertpec.greencharge.charger.persistence.Reservation;
import io.github.albertpec.greencharge.charger.persistence.ReservationStatus;
import io.github.albertpec.greencharge.common.error.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ReservationControllerTest {

    private static final UUID USER_ID =
            UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final LocalDateTime START =
            LocalDateTime.of(2026, 12, 2, 10, 0);

    @Mock
    private ReservationService reservationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ReservationController controller = new ReservationController(reservationService);
        Clock clock = Clock.fixed(
                Instant.parse("2026-12-01T15:43:57Z"),
                ZoneOffset.UTC);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler(clock))
                .build();
    }

    @Test
    void createReturnsCreatedReservation() throws Exception {
        Reservation reservation = reservation(
                10L,
                charger(1L, "Alpha"),
                START,
                START.plusHours(2),
                ReservationStatus.ACTIVE,
                START.minusHours(1),
                null);
        when(reservationService.create(USER_ID, 1L, START, 2))
                .thenReturn(reservation);

        mockMvc.perform(post("/api/reservations")
                        .header("X-User-Id", USER_ID.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "chargerId": 1,
                                  "startTime": "2026-12-02T10:00:00",
                                  "durationHours": 2
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.chargerId").value(1))
                .andExpect(jsonPath("$.chargerName").value("Alpha"))
                .andExpect(jsonPath("$.startTime").value("2026-12-02T10:00:00"))
                .andExpect(jsonPath("$.endTime").value("2026-12-02T12:00:00"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.cancelledAt").doesNotExist());

        verify(reservationService).create(USER_ID, 1L, START, 2);
    }

    @Test
    void createRequiresAllRequestFields() throws Exception {
        mockMvc.perform(post("/api/reservations")
                        .header("X-User-Id", USER_ID.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "chargerId": 1
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        verifyNoInteractions(reservationService);
    }

    @Test
    void createRequiresUserHeader() throws Exception {
        mockMvc.perform(post("/api/reservations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "chargerId": 1,
                                  "startTime": "2026-12-02T10:00:00",
                                  "durationHours": 2
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Missing required header: X-User-Id"));

        verifyNoInteractions(reservationService);
    }

    @Test
    void createRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/reservations")
                        .header("X-User-Id", USER_ID.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));

        verifyNoInteractions(reservationService);
    }

    @Test
    void createMapsServiceConflictToConflictResponse() throws Exception {
        when(reservationService.create(USER_ID, 1L, START, 2))
                .thenThrow(ReservationConflictException.overlap());

        mockMvc.perform(post("/api/reservations")
                        .header("X-User-Id", USER_ID.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "chargerId": 1,
                                  "startTime": "2026-12-02T10:00:00",
                                  "durationHours": 2
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESERVATION_OVERLAP"))
                .andExpect(jsonPath("$.message")
                        .value("The charger is already reserved in the selected time"));
    }

    @Test
    void listReturnsReservationsForUser() throws Exception {
        Reservation reservation = reservation(
                10L,
                charger(1L, "Alpha"),
                START,
                START.plusHours(2),
                ReservationStatus.ACTIVE,
                START.minusHours(1),
                null);
        when(reservationService.findForUser(USER_ID)).thenReturn(List.of(reservation));

        mockMvc.perform(get("/api/reservations")
                        .header("X-User-Id", USER_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].chargerName").value("Alpha"))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        verify(reservationService).findForUser(USER_ID);
    }

    @Test
    void cancelReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/reservations/10")
                        .header("X-User-Id", USER_ID.toString()))
                .andExpect(status().isNoContent());

        verify(reservationService).cancel(USER_ID, 10L);
    }

    @Test
    void cancelMapsNotFoundReservationToNotFoundResponse() throws Exception {
        org.mockito.Mockito.doThrow(new ReservationNotFoundException(10L))
                .when(reservationService).cancel(USER_ID, 10L);

        mockMvc.perform(delete("/api/reservations/10")
                        .header("X-User-Id", USER_ID.toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("RESERVATION_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Reservation 10 not found"));
    }

    private static Charger charger(Long id, String name) {
        Charger charger = org.mockito.Mockito.mock(Charger.class);
        when(charger.getId()).thenReturn(id);
        when(charger.getName()).thenReturn(name);
        return charger;
    }

    private static Reservation reservation(
            Long id,
            Charger charger,
            LocalDateTime start,
            LocalDateTime end,
            ReservationStatus status,
            LocalDateTime createdAt,
            LocalDateTime cancelledAt) {
        Reservation reservation = org.mockito.Mockito.mock(Reservation.class);
        when(reservation.getId()).thenReturn(id);
        when(reservation.getCharger()).thenReturn(charger);
        when(reservation.getStartTime()).thenReturn(start);
        when(reservation.getEndTime()).thenReturn(end);
        when(reservation.getStatus()).thenReturn(status);
        when(reservation.getCreatedAt()).thenReturn(createdAt);
        when(reservation.getCancelledAt()).thenReturn(cancelledAt);
        return reservation;
    }
}
