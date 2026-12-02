package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.CourseType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseTypeRepository extends JpaRepository<CourseType, Long> {

    Optional<CourseType> findByName(String name);

    boolean existsByName(String name);
}
