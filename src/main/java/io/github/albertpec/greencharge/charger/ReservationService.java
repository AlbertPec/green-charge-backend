package io.github.albertpec.greencharge.charger;

import io.github.albertpec.greencharge.charger.domain.ReservationRules;
import io.github.albertpec.greencharge.charger.exception.ChargerNotFoundException;
import io.github.albertpec.greencharge.charger.exception.ReservationConflictException;
import io.github.albertpec.greencharge.charger.exception.ReservationNotFoundException;
import io.github.albertpec.greencharge.charger.persistence.Charger;
import io.github.albertpec.greencharge.charger.persistence.ChargerRepository;
import io.github.albertpec.greencharge.charger.persistence.Reservation;
import io.github.albertpec.greencharge.charger.persistence.ReservationRepository;
import io.github.albertpec.greencharge.charger.persistence.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Creating, listing and cancelling reservations. All times are UTC. */
@Service
@RequiredArgsConstructor
public class ReservationService {

    /** PostgreSQL SQLState of an exclusion constraint violation (our "no overlap" constraint). */
    private static final String SQL_STATE_EXCLUSION_VIOLATION = "23P01";

    private final ChargerRepository chargerRepository;
    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final ReservationRules rules;
    private final Clock clock;

    /**
     * Creates a reservation.
     *
     * <p>Overlap is guarded twice. The pre-check gives a clean error in the normal case; the
     * database exclusion constraint is the real guarantee when two requests for the same charger
     * race: the second insert waits for the first to commit and then fails, which is translated
     * to the same 409.
     */
    @Transactional
    public Reservation create(UUID userId, Long chargerId, LocalDateTime start, int durationHours) {
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime end = rules.validateAndGetEnd(start, durationHours, now);

        Charger charger = chargerRepository.findById(chargerId)
                .orElseThrow(() -> new ChargerNotFoundException(chargerId));

        if (!reservationRepository.findActiveOverlapping(chargerId, start, end).isEmpty()) {
            throw ReservationConflictException.overlap();
        }

        userRepository.insertIfAbsent(userId);

        try {
            return reservationRepository.saveAndFlush(
                    Reservation.create(charger, userId, start, end, now));
        } catch (DataIntegrityViolationException e) {
            if (isExclusionViolation(e)) {
                throw ReservationConflictException.overlap();
            }
            throw e;
        }
    }

    /** All reservations of the user (also cancelled ones), newest first. */
    @Transactional(readOnly = true)
    public List<Reservation> findForUser(UUID userId) {
        return reservationRepository.findByUserIdOrderByStartTimeDesc(userId);
    }

    /**
     * Cancels the user's reservation (status change, the row is kept).
     * Idempotent: an already cancelled reservation is not an error.
     * A reservation that has already started cannot be cancelled.
     * Another user's reservation is reported as not found.
     */
    @Transactional
    public void cancel(UUID userId, Long reservationId) {
        Reservation reservation = reservationRepository.findByIdAndUserId(reservationId, userId)
                .orElseThrow(() -> new ReservationNotFoundException(reservationId));

        if (!reservation.isActive()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (!reservation.getStartTime().isAfter(now)) {
            throw ReservationConflictException.notCancellable();
        }
        reservation.cancel(now); // persisted by dirty checking at commit
    }

    private boolean isExclusionViolation(Throwable throwable) {
        for (Throwable t = throwable; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && SQL_STATE_EXCLUSION_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}