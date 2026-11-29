package io.github.albertpec.greencharge.charger.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity of table {@code reservation}. All times are UTC.
 * Business rules (30-minute grid, 1-6 hours, not in the past) are checked by ReservationRules
 * before {@link #create}; this class only holds state and the cancel transition.
 */
@Entity
@Table(name = "reservation")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "charger_id", nullable = false)
    private Charger charger;

    /** Plain UUID instead of a relation: the user row is guaranteed by the foreign key in the database. */
    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ReservationStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    public static Reservation create(Charger charger, UUID userId,
                                     LocalDateTime startTime, LocalDateTime endTime,
                                     LocalDateTime now) {
        Reservation reservation = new Reservation();
        reservation.charger = charger;
        reservation.userId = userId;
        reservation.startTime = startTime;
        reservation.endTime = endTime;
        reservation.status = ReservationStatus.ACTIVE;
        reservation.createdAt = now;
        return reservation;
    }

    /** Idempotent: cancelling an already cancelled reservation changes nothing. */
    public void cancel(LocalDateTime now) {
        if (status == ReservationStatus.CANCELLED) {
            return;
        }
        status = ReservationStatus.CANCELLED;
        cancelledAt = now;
    }

    public boolean isActive() {
        return status == ReservationStatus.ACTIVE;
    }
}