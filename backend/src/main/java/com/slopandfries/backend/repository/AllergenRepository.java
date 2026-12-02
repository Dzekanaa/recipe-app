package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.Allergen;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AllergenRepository extends JpaRepository<Allergen, Long> {

    Optional<Allergen> findByName(String name);

    boolean existsByName(String name);
}
