package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.CourseType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseTypeRepository extends LookupRepository<CourseType> {

    @Query("select count(r) from Recipe r where r.courseType.id = :id")
    long countRecipesUsing(@Param("id") Long id);
}
