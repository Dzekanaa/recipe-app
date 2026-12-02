package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.MealType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MealTypeRepository extends JpaRepository<MealType, Long> {

    Optional<MealType> findByName(String name);

    boolean existsByName(String name);
}
