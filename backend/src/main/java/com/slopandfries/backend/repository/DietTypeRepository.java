package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.DietType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DietTypeRepository extends LookupRepository<DietType> {

    @Query("select count(r) from Recipe r where r.dietType.id = :id")
    long countRecipesUsing(@Param("id") Long id);
}
