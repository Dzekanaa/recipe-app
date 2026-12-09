package com.slopandfries.backend.model;

// Status of an IngredientCategoryRequest.
public enum RequestStatus {
    PENDING,
    ACCEPTED,
    REJECTED,
    // rejected, and the admin put the ingredient in an existing category instead
    ALTERNATIVE_PROPOSED
}
