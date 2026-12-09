package com.slopandfries.backend.dto;

// Ingredient in a dropdown, with its current category.
public record IngredientOptionDto(Long id, String name, String categoryName) {
}
