package io.github.albertpec.greencharge.charger.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {

    /** "My reservations" including cancelled ones, newest first. Charger is fetched together. */
    @EntityGraph(attributePaths = "charger")
    List<Reservation> findByUserIdOrderByStartTimeDesc(UUID userId);

    /** Ownership lookup: a reservation of another user is simply "not found". */
    @EntityGraph(attributePaths = "charger")
    Optional<Reservation> findByIdAndUserId(Long id, UUID userId);

    /**
     * Reservations of the charger with the given status that overlap the half-open range [from, to).
     * Same semantics as the database exclusion constraint: back-to-back reservations do not overlap.
     */
    @Query("""
            select r from Reservation r
            where r.charger.id = :chargerId
              and r.status = :status
              and r.startTime < :to
              and r.endTime > :from
            order by r.startTime
            """)
    List<Reservation> findOverlapping(@Param("chargerId") Long chargerId,
                                      @Param("status") ReservationStatus status,
                                      @Param("from") LocalDateTime from,
                                      @Param("to") LocalDateTime to);

    /** Used both for the pre-check before saving and for the charger schedule (calendar view). */
    default List<Reservation> findActiveOverlapping(Long chargerId, LocalDateTime from, LocalDateTime to) {
        return findOverlapping(chargerId, ReservationStatus.ACTIVE, from, to);
    }
}