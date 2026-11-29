package io.github.albertpec.greencharge.charger.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface UserRepository extends JpaRepository<AppUser, UUID> {

    /**
     * Creates the user row if it does not exist yet. Safe when two first requests of the same
     * user arrive at once (ON CONFLICT DO NOTHING). Must be called inside a transaction,
     * before inserting a reservation (foreign key reservation.user_id -> users.id).
     */
    @Modifying
    @Query(value = "INSERT INTO users (id) VALUES (:id) ON CONFLICT DO NOTHING", nativeQuery = true)
    void insertIfAbsent(@Param("id") UUID id);
}