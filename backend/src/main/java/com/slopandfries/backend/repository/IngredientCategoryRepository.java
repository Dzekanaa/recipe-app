package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.IngredientCategory;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IngredientCategoryRepository extends JpaRepository<IngredientCategory, Long> {

    Optional<IngredientCategory> findByName(String name);

    boolean existsByName(String name);
}
