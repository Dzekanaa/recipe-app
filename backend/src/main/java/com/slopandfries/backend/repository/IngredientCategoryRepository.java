package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.IngredientCategory;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IngredientCategoryRepository extends LookupRepository<IngredientCategory> {

    Optional<IngredientCategory> findByNameIgnoreCase(String name);

    @Query("select count(i) from Ingredient i where i.category.id = :id")
    long countIngredientsUsing(@Param("id") Long id);

    // category requests that point to this category as the admin's alternative
    @Query("select count(r) from IngredientCategoryRequest r where r.proposedCategory.id = :id")
    long countRequestsProposing(@Param("id") Long id);
}
