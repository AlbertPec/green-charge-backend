package io.github.albertpec.greencharge.charger.domain;

import io.github.albertpec.greencharge.charger.exception.InvalidReservationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationRulesTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 28, 12, 0);

    private final ReservationRules rules = new ReservationRules(30);

    // --- valid requests ---

    @Test
    void returnsEndTimeForValidReservation() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 28, 13, 0);

        assertThat(rules.validateAndGetEnd(start, 1, NOW))
                .isEqualTo(LocalDateTime.of(2026, 11, 28, 14, 0));
    }

    @Test
    void acceptsHalfHourStartAndMaximumDuration() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 28, 14, 30);

        assertThat(rules.validateAndGetEnd(start, 6, NOW))
                .isEqualTo(LocalDateTime.of(2026, 11, 28, 20, 30));
    }

    @Test
    void acceptsReservationCrossingMidnight() {
        LocalDateTime start = LocalDateTime.of(2026, 11, 28, 23, 30);

        assertThat(rules.validateAndGetEnd(start, 3, NOW))
                .isEqualTo(LocalDateTime.of(2026, 11, 29, 2, 30));
    }

    @Test
    void acceptsStartEqualToNow() {
        assertThatCode(() -> rules.validateAndGetEnd(NOW, 1, NOW)).doesNotThrowAnyException();
    }

    // --- duration ---

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 7, 24})
    void rejectsDurationOutsideOneToSixHours(int hours) {
        assertRejected(NOW.plusHours(1), hours, "INVALID_DURATION");
    }

    // --- slot grid ---

    @ParameterizedTest
    @ValueSource(ints = {1, 15, 29, 31, 45, 59})
    void rejectsStartNotOnSlotBoundary(int minute) {
        assertRejected(NOW.plusHours(1).withMinute(minute), 2, "START_NOT_ON_SLOT_BOUNDARY");
    }

    @Test
    void rejectsStartWithSeconds() {
        assertRejected(NOW.plusHours(1).withSecond(30), 2, "START_NOT_ON_SLOT_BOUNDARY");
    }

    @Test
    void rejectsStartWithNanoseconds() {
        assertRejected(NOW.plusHours(1).withNano(1), 2, "START_NOT_ON_SLOT_BOUNDARY");
    }

    // --- past ---

    @Test
    void rejectsStartInThePast() {
        assertRejected(LocalDateTime.of(2026, 11, 28, 11, 30), 1, "START_IN_PAST");
    }

    @Test
    void rejectsStartOnPreviousDay() {
        assertRejected(LocalDateTime.of(2026, 11, 27, 12, 0), 1, "START_IN_PAST");
    }

    // --- order of checks ---

    @Test
    void reportsDurationBeforeOtherViolations() {
        // invalid duration, off-grid and in the past at the same time
        assertRejected(LocalDateTime.of(2026, 11, 27, 10, 15), 9, "INVALID_DURATION");
    }

    @Test
    void reportsSlotBoundaryBeforePast() {
        // off-grid and in the past at the same time
        assertRejected(LocalDateTime.of(2026, 11, 27, 10, 15), 2, "START_NOT_ON_SLOT_BOUNDARY");
    }

    // --- configuration ---

    @ParameterizedTest
    @ValueSource(ints = {-5, 0, 7, 25})
    void rejectsInvalidSlotMinutes(int slotMinutes) {
        assertThatThrownBy(() -> new ReservationRules(slotMinutes))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {15, 30, 60})
    void acceptsSlotMinutesDividingAnHour(int slotMinutes) {
        assertThatCode(() -> new ReservationRules(slotMinutes)).doesNotThrowAnyException();
    }

    @Test
    void usesConfiguredSlotSize() {
        ReservationRules quarterHour = new ReservationRules(15);
        LocalDateTime start = NOW.plusHours(1).withMinute(15);

        assertThat(quarterHour.validateAndGetEnd(start, 1, NOW))
                .isEqualTo(start.plusHours(1));
        assertRejected(start, 1, "START_NOT_ON_SLOT_BOUNDARY"); // rejected by the 30-minute rules
    }

    private void assertRejected(LocalDateTime start, int hours, String expectedCode) {
        assertThatThrownBy(() -> rules.validateAndGetEnd(start, hours, NOW))
                .isInstanceOf(InvalidReservationException.class)
                .hasFieldOrPropertyWithValue("code", expectedCode);
    }
}