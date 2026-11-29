package io.github.albertpec.greencharge.charger;

import io.github.albertpec.greencharge.charger.domain.ReservationRules;
import io.github.albertpec.greencharge.charger.exception.ChargerNotFoundException;
import io.github.albertpec.greencharge.charger.exception.InvalidReservationException;
import io.github.albertpec.greencharge.charger.exception.ReservationConflictException;
import io.github.albertpec.greencharge.charger.exception.ReservationNotFoundException;
import io.github.albertpec.greencharge.charger.persistence.Charger;
import io.github.albertpec.greencharge.charger.persistence.ChargerRepository;
import io.github.albertpec.greencharge.charger.persistence.Reservation;
import io.github.albertpec.greencharge.charger.persistence.ReservationRepository;
import io.github.albertpec.greencharge.charger.persistence.ReservationStatus;
import io.github.albertpec.greencharge.charger.persistence.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-28T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 28, 12, 0);
    private static final UUID USER = UUID.randomUUID();
    private static final Long CHARGER_ID = 1L;
    private static final LocalDateTime START = NOW.plusHours(2);

    @Mock
    private ChargerRepository chargerRepository;
    @Mock
    private ReservationRepository reservationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private Charger charger;

    private ReservationService service;

    @BeforeEach
    void setUp() {
        service = new ReservationService(chargerRepository, reservationRepository, userRepository,
                new ReservationRules(30), CLOCK);
    }

    // --- create ---

    @Test
    void createSavesReservationWithCalculatedEnd() {
        LocalDateTime end = START.plusHours(2);
        when(chargerRepository.findById(CHARGER_ID)).thenReturn(Optional.of(charger));
        when(reservationRepository.findActiveOverlapping(CHARGER_ID, START, end)).thenReturn(List.of());
        when(reservationRepository.saveAndFlush(any(Reservation.class))).thenAnswer(i -> i.getArgument(0));

        Reservation result = service.create(USER, CHARGER_ID, START, 2);

        assertThat(result.getStartTime()).isEqualTo(START);
        assertThat(result.getEndTime()).isEqualTo(end);
        assertThat(result.getUserId()).isEqualTo(USER);
        assertThat(result.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
        assertThat(result.getCreatedAt()).isEqualTo(NOW);
        verify(userRepository).insertIfAbsent(USER);
    }

    @Test
    void createRejectsOverlapFoundByPreCheck() {
        LocalDateTime end = START.plusHours(1);
        when(chargerRepository.findById(CHARGER_ID)).thenReturn(Optional.of(charger));
        when(reservationRepository.findActiveOverlapping(CHARGER_ID, START, end))
                .thenReturn(List.of(mock(Reservation.class)));

        assertThatThrownBy(() -> service.create(USER, CHARGER_ID, START, 1))
                .isInstanceOf(ReservationConflictException.class)
                .hasFieldOrPropertyWithValue("code", "RESERVATION_OVERLAP");

        verify(reservationRepository, never()).saveAndFlush(any());
        verifyNoInteractions(userRepository);
    }

    @Test
    void createTranslatesDatabaseExclusionViolationToConflict() {
        LocalDateTime end = START.plusHours(1);
        when(chargerRepository.findById(CHARGER_ID)).thenReturn(Optional.of(charger));
        when(reservationRepository.findActiveOverlapping(CHARGER_ID, START, end)).thenReturn(List.of());
        when(reservationRepository.saveAndFlush(any(Reservation.class)))
                .thenThrow(new DataIntegrityViolationException("overlap",
                        new SQLException("conflicting key value", "23P01")));

        assertThatThrownBy(() -> service.create(USER, CHARGER_ID, START, 1))
                .isInstanceOf(ReservationConflictException.class)
                .hasFieldOrPropertyWithValue("code", "RESERVATION_OVERLAP");
    }

    @Test
    void createRethrowsOtherIntegrityViolations() {
        LocalDateTime end = START.plusHours(1);
        DataIntegrityViolationException foreignKeyViolation = new DataIntegrityViolationException(
                "fk", new SQLException("foreign key violation", "23503"));
        when(chargerRepository.findById(CHARGER_ID)).thenReturn(Optional.of(charger));
        when(reservationRepository.findActiveOverlapping(CHARGER_ID, START, end)).thenReturn(List.of());
        when(reservationRepository.saveAndFlush(any(Reservation.class))).thenThrow(foreignKeyViolation);

        assertThatThrownBy(() -> service.create(USER, CHARGER_ID, START, 1))
                .isSameAs(foreignKeyViolation);
    }

    @Test
    void createFailsWhenChargerDoesNotExist() {
        when(chargerRepository.findById(CHARGER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(USER, CHARGER_ID, START, 1))
                .isInstanceOf(ChargerNotFoundException.class);

        verifyNoInteractions(userRepository, reservationRepository);
    }

    @Test
    void createRejectsInvalidRequestBeforeTouchingTheDatabase() {
        assertThatThrownBy(() -> service.create(USER, CHARGER_ID, START, 9))
                .isInstanceOf(InvalidReservationException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_DURATION");

        verifyNoInteractions(chargerRepository, reservationRepository, userRepository);
    }

    // --- cancel ---

    @Test
    void cancelMarksOwnFutureReservationAsCancelled() {
        Reservation reservation = Reservation.create(charger, USER, START, START.plusHours(1), NOW);
        when(reservationRepository.findByIdAndUserId(5L, USER)).thenReturn(Optional.of(reservation));

        service.cancel(USER, 5L);

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.CANCELLED);
        assertThat(reservation.getCancelledAt()).isEqualTo(NOW);
    }

    @Test
    void cancelReportsNotFoundForUnknownOrForeignReservation() {
        when(reservationRepository.findByIdAndUserId(5L, USER)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.cancel(USER, 5L))
                .isInstanceOf(ReservationNotFoundException.class);
    }

    @Test
    void cancelIsIdempotentForAlreadyCancelledReservation() {
        LocalDateTime earlier = NOW.minusHours(5);
        Reservation reservation = Reservation.create(charger, USER, NOW.minusHours(3), NOW.minusHours(2), earlier);
        reservation.cancel(earlier);
        when(reservationRepository.findByIdAndUserId(5L, USER)).thenReturn(Optional.of(reservation));

        assertThatCode(() -> service.cancel(USER, 5L)).doesNotThrowAnyException();

        assertThat(reservation.getCancelledAt()).isEqualTo(earlier);
    }

    @Test
    void cancelRejectsReservationThatAlreadyStarted() {
        Reservation reservation = Reservation.create(charger, USER, NOW.minusHours(1), NOW.plusHours(1), NOW.minusDays(1));
        when(reservationRepository.findByIdAndUserId(5L, USER)).thenReturn(Optional.of(reservation));

        assertThatThrownBy(() -> service.cancel(USER, 5L))
                .isInstanceOf(ReservationConflictException.class)
                .hasFieldOrPropertyWithValue("code", "RESERVATION_NOT_CANCELLABLE");

        assertThat(reservation.getStatus()).isEqualTo(ReservationStatus.ACTIVE);
    }

    // --- list ---

    @Test
    void findForUserDelegatesToRepository() {
        Reservation reservation = Reservation.create(charger, USER, START, START.plusHours(1), NOW);
        when(reservationRepository.findByUserIdOrderByStartTimeDesc(USER)).thenReturn(List.of(reservation));

        assertThat(service.findForUser(USER)).containsExactly(reservation);
    }
}