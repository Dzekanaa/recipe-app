package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.PreparationType;
import com.slopandfries.backend.model.UnitOfMeasure;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

// JSON part "recipe" of POST /api/recipes. The files (main photo, additional photos, video)
// are separate multipart parts, see RecipeController.
//
// Rules that depend on more than one field (step duration by step type, duplicate ingredients)
// are checked in RecipeService.
public record CreateRecipeRequest(
        @NotBlank(message = "Enter the name of the recipe.")
        @Size(max = 150, message = "The name can have at most 150 characters.")
        String title,

        @NotNull(message = "Enter the number of servings.")
        @Min(value = 1, message = "A recipe must have at least 1 serving.")
        @Max(value = 100, message = "A recipe can have at most 100 servings.")
        Integer servings,

        // total preparation time in minutes
        @NotNull(message = "Enter the preparation time.")
        @Min(value = 1, message = "The preparation time must be at least 1 minute.")
        @Max(value = 10080, message = "The preparation time can be at most 7 days (10080 minutes).")
        Integer totalTime,

        // optional, kcal per serving
        @Min(value = 0, message = "Calories cannot be negative.")
        @Max(value = 10000, message = "Calories can be at most 10000 kcal per serving.")
        Integer calories,

        @NotNull(message = "Choose a course type.") Long courseTypeId,
        @NotNull(message = "Choose a meal type.") Long mealTypeId,
        @NotNull(message = "Choose a diet type.") Long dietTypeId,

        @Size(max = 5000, message = "The story can have at most 5000 characters.")
        String story,

        // optional; when latitude/longitude are missing the backend geocodes the names
        @Valid OriginRequest origin,

        @NotEmpty(message = "Add at least one ingredient.")
        @Size(max = 50, message = "A recipe can have at most 50 ingredients.")
        List<@NotNull(message = "Every ingredient row must be filled in.") @Valid IngredientRequest> ingredients,

        @NotEmpty(message = "Add at least one preparation step.")
        @Size(max = 50, message = "A recipe can have at most 50 steps.")
        List<@NotNull(message = "Every step must be filled in.") @Valid StepRequest> steps) {

    // quantity is optional ("salt to taste")
    public record IngredientRequest(
            @NotNull(message = "Choose an ingredient in every row.") Long ingredientId,
            @Positive(message = "The quantity must be greater than 0.") Double quantity,
            @NotNull(message = "Choose a unit for every ingredient.") UnitOfMeasure unit) {
    }

    // duration in minutes; required only when preparationType.requiresDuration()
    public record StepRequest(
            @NotBlank(message = "Every step needs a title.")
            @Size(max = 150, message = "A step title can have at most 150 characters.")
            String title,

            @Size(max = 2000, message = "A step description can have at most 2000 characters.")
            String description,

            @NotNull(message = "Choose the type of every step.")
            PreparationType preparationType,

            @Min(value = 1, message = "A step must last at least 1 minute.")
            @Max(value = 1440, message = "A step can last at most 24 hours (1440 minutes).")
            Integer duration) {
    }

    public record OriginRequest(
            @Size(max = 100, message = "The country can have at most 100 characters.") String country,
            @Size(max = 100, message = "The region can have at most 100 characters.") String region,
            @Size(max = 100, message = "The city can have at most 100 characters.") String city,
            @DecimalMin(value = "-90", message = "Invalid latitude.")
            @DecimalMax(value = "90", message = "Invalid latitude.") Double latitude,
            @DecimalMin(value = "-180", message = "Invalid longitude.")
            @DecimalMax(value = "180", message = "Invalid longitude.") Double longitude) {
    }
}
