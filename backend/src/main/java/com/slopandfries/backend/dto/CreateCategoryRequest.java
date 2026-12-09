package com.slopandfries.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// Body of POST /api/users/me/category-requests
public record CreateCategoryRequest(
        @NotNull(message = "Choose the ingredient.") Long ingredientId,
        @NotBlank(message = "Enter the name of the new category.")
        @Size(max = 100, message = "The category name can have at most 100 characters.")
        String suggestedCategoryName,
        @Size(max = 1000, message = "The explanation can have at most 1000 characters.") String explanation) {
}
