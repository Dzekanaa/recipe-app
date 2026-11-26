package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.DietType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DietTypeRepository extends JpaRepository<DietType, Long> {

    Optional<DietType> findByName(String name);

    boolean existsByName(String name);
}
