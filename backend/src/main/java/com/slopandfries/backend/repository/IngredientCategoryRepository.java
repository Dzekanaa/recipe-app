package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.IngredientCategory;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IngredientCategoryRepository extends LookupRepository<IngredientCategory> {

    @Query("select count(i) from Ingredient i where i.category.id = :id")
    long countIngredientsUsing(@Param("id") Long id);
}
