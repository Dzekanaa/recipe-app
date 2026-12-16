package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.PreparationType;
import com.slopandfries.backend.model.UnitOfMeasure;
import java.time.LocalDateTime;
import java.util.List;

// Full recipe, returned after creating it and by GET /api/recipes/{id}.
// allergens are calculated from the ingredients, they are not stored on the recipe.
// Photo/video URLs are either "/api/files/recipe-media/<name>" (uploaded) or absolute (seeded data).
public record RecipeDetailsDto(
        Long id,
        String title,
        LookupDto courseType,
        LookupDto mealType,
        LookupDto dietType,
        Integer servings,
        Integer totalTime,
        Integer calories,
        String story,
        String mainPhotoUrl,
        List<String> photoUrls,
        String videoUrl,
        OriginDto origin,
        RegionDto authorRegion,
        AuthorDto author,
        LocalDateTime createdAt,
        List<IngredientLineDto> ingredients,
        List<StepDto> steps,
        List<String> allergens) {

    public record AuthorDto(Long id, String username) {
    }

    public record OriginDto(String country, String region, String city, Double latitude, Double longitude) {
    }

    public record IngredientLineDto(Long ingredientId, String name, Double quantity, UnitOfMeasure unit) {
    }

    public record StepDto(int stepNumber, String title, String description,
                          PreparationType preparationType, Integer duration) {
    }
}
