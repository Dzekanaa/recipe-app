package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.Allergen;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AllergenRepository extends LookupRepository<Allergen> {

    @Query("select count(i) from Ingredient i join i.allergens a where a.id = :id")
    long countIngredientsUsing(@Param("id") Long id);

    // users who marked this allergen in their profile
    @Query("select count(u) from User u join u.allergies a where a.id = :id")
    long countUsersUsing(@Param("id") Long id);
}
