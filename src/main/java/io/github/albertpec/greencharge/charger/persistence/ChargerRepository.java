package io.github.albertpec.greencharge.charger.persistence;


import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChargerRepository extends JpaRepository<Charger, Long> {

    List<Charger> findAllByOrderByNameAsc();
}
