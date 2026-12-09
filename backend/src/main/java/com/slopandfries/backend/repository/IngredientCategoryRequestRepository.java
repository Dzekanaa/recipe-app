package com.slopandfries.backend.repository;

import com.slopandfries.backend.model.IngredientCategoryRequest;
import com.slopandfries.backend.model.RequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IngredientCategoryRequestRepository extends JpaRepository<IngredientCategoryRequest, Long> {

    Page<IngredientCategoryRequest> findByStatus(RequestStatus status, Pageable pageable);

    // the same user already waits for the same category for the same ingredient
    boolean existsByAuthorIdAndIngredientIdAndSuggestedCategoryNameIgnoreCaseAndStatus(
            Long authorId, Long ingredientId, String suggestedCategoryName, RequestStatus status);
}
