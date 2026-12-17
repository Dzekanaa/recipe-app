package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.UnitOfMeasure;
import java.util.List;

// Ingredient for the recipe form: the default unit is preselected,
// the allergens let the form show detected allergens while the user is typing.
public record IngredientDetailsDto(
        Long id,
        String name,
        String categoryName,
        UnitOfMeasure defaultUnit,
        List<String> allergens) {
}
