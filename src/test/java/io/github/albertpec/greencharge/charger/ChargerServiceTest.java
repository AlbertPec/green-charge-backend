package io.github.albertpec.greencharge.charger;

import io.github.albertpec.greencharge.charger.exception.ChargerNotFoundException;
import io.github.albertpec.greencharge.charger.exception.InvalidScheduleRangeException;
import io.github.albertpec.greencharge.charger.persistence.Charger;
import io.github.albertpec.greencharge.charger.persistence.ChargerRepository;
import io.github.albertpec.greencharge.charger.persistence.Reservation;
import io.github.albertpec.greencharge.charger.persistence.ReservationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChargerServiceTest {

    private static final Long CHARGER_ID = 1L;
    private static final LocalDateTime FROM = LocalDateTime.of(2026, 11, 28, 0, 0);
    private static final LocalDateTime TO = FROM.plusDays(7);

    @Mock
    private ChargerRepository chargerRepository;
    @Mock
    private ReservationRepository reservationRepository;

    private ChargerService service;

    @BeforeEach
    void setUp() {
        service = new ChargerService(chargerRepository, reservationRepository);
    }

    // --- findAll ---

    @Test
    void findAllReturnsChargersFromRepository() {
        List<Charger> chargers = List.of(mock(Charger.class), mock(Charger.class));
        when(chargerRepository.findAllByOrderByNameAsc()).thenReturn(chargers);

        assertThat(service.findAll()).isEqualTo(chargers);
    }

    // --- getSchedule ---

    @Test
    void getScheduleReturnsActiveOverlappingReservations() {
        List<Reservation> reservations = List.of(mock(Reservation.class));
        when(chargerRepository.existsById(CHARGER_ID)).thenReturn(true);
        when(reservationRepository.findActiveOverlapping(CHARGER_ID, FROM, TO)).thenReturn(reservations);

        assertThat(service.getSchedule(CHARGER_ID, FROM, TO)).isEqualTo(reservations);
    }

    @Test
    void getScheduleReportsUnknownCharger() {
        when(chargerRepository.existsById(CHARGER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getSchedule(CHARGER_ID, FROM, TO))
                .isInstanceOf(ChargerNotFoundException.class);

        verifyNoInteractions(reservationRepository);
    }

    @Test
    void getScheduleRejectsEmptyRange() {
        assertThatThrownBy(() -> service.getSchedule(CHARGER_ID, FROM, FROM))
                .isInstanceOf(InvalidScheduleRangeException.class)
                .hasFieldOrPropertyWithValue("code", "INVALID_SCHEDULE_RANGE");

        verifyNoInteractions(chargerRepository, reservationRepository);
    }

    @Test
    void getScheduleRejectsReversedRange() {
        assertThatThrownBy(() -> service.getSchedule(CHARGER_ID, TO, FROM))
                .isInstanceOf(InvalidScheduleRangeException.class);

        verifyNoInteractions(chargerRepository, reservationRepository);
    }

    @Test
    void getScheduleRejectsRangeLongerThanLimit() {
        LocalDateTime tooFar = FROM.plus(ChargerService.MAX_SCHEDULE_RANGE).plusMinutes(1);

        assertThatThrownBy(() -> service.getSchedule(CHARGER_ID, FROM, tooFar))
                .isInstanceOf(InvalidScheduleRangeException.class);

        verifyNoInteractions(chargerRepository, reservationRepository);
    }

    @Test
    void getScheduleAcceptsRangeExactlyAtLimit() {
        LocalDateTime limit = FROM.plus(ChargerService.MAX_SCHEDULE_RANGE);
        when(chargerRepository.existsById(CHARGER_ID)).thenReturn(true);
        when(reservationRepository.findActiveOverlapping(CHARGER_ID, FROM, limit)).thenReturn(List.of());

        assertThatCode(() -> service.getSchedule(CHARGER_ID, FROM, limit)).doesNotThrowAnyException();
    }
}