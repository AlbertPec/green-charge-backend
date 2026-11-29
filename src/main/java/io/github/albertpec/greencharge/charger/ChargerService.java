package io.github.albertpec.greencharge.charger;

import io.github.albertpec.greencharge.charger.exception.ChargerNotFoundException;
import io.github.albertpec.greencharge.charger.exception.InvalidScheduleRangeException;
import io.github.albertpec.greencharge.charger.persistence.Charger;
import io.github.albertpec.greencharge.charger.persistence.ChargerRepository;
import io.github.albertpec.greencharge.charger.persistence.Reservation;
import io.github.albertpec.greencharge.charger.persistence.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/** Read access to chargers and to their schedule (occupied time slots). All times are UTC. */
@Service
@RequiredArgsConstructor
public class ChargerService {

    /** Upper bound of a schedule query, so a single request cannot pull the whole table. */
    static final Duration MAX_SCHEDULE_RANGE = Duration.ofDays(31);

    private final ChargerRepository chargerRepository;
    private final ReservationRepository reservationRepository;

    @Transactional(readOnly = true)
    public List<Charger> findAll() {
        return chargerRepository.findAllByOrderByNameAsc();
    }

    /**
     * Active reservations of the charger that overlap the half-open range [from, to), earliest first.
     * Contains reservations of all users; the caller decides how much of each to expose.
     */
    @Transactional(readOnly = true)
    public List<Reservation> getSchedule(Long chargerId, LocalDateTime from, LocalDateTime to) {
        if (!from.isBefore(to)) {
            throw new InvalidScheduleRangeException("'from' must be before 'to'");
        }
        if (Duration.between(from, to).compareTo(MAX_SCHEDULE_RANGE) > 0) {
            throw new InvalidScheduleRangeException(
                    "Schedule range cannot exceed " + MAX_SCHEDULE_RANGE.toDays() + " days");
        }
        if (!chargerRepository.existsById(chargerId)) {
            throw new ChargerNotFoundException(chargerId);
        }
        return reservationRepository.findActiveOverlapping(chargerId, from, to);
    }
}