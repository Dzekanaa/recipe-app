package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.MealType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MealTypeRepository extends LookupRepository<MealType> {

    @Query("select count(r) from Recipe r where r.mealType.id = :id")
    long countRecipesUsing(@Param("id") Long id);
}
