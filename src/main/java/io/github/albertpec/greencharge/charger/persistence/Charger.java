package io.github.albertpec.greencharge.charger.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Entity of table {@code charger}. Read-only from the application's point of view (seeded by Flyway). */
@Entity
@Table(name = "charger")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Charger {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String location;

    @Column(name = "power_kw", nullable = false)
    private int powerKw;
}
