package com.slopandfries.backend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.slopandfries.backend.config.DataSeeder;
import com.slopandfries.backend.model.Recipe;
import com.slopandfries.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class DataSeederTests {

    @Autowired private DataSeeder seeder;
    @Autowired private CourseTypeRepository courseTypes;
    @Autowired private MealTypeRepository mealTypes;
    @Autowired private DietTypeRepository dietTypes;
    @Autowired private IngredientCategoryRepository categories;
    @Autowired private AllergenRepository allergens;
    @Autowired private IngredientRepository ingredients;
    @Autowired private RecipeRepository recipes;

    @Test
    void seedsAllValuesFromTheSpecification() {
        DataSeeder.COURSE_TYPES.forEach(n -> assertTrue(courseTypes.existsByName(n), n));
        DataSeeder.MEAL_TYPES.forEach(n -> assertTrue(mealTypes.existsByName(n), n));
        DataSeeder.DIET_TYPES.forEach(n -> assertTrue(dietTypes.existsByName(n), n));
        DataSeeder.INGREDIENT_CATEGORIES.forEach(n -> assertTrue(categories.existsByName(n), n));
        DataSeeder.ALLERGENS.forEach(n -> assertTrue(allergens.existsByName(n), n));
    }

    @Test
    void seedsSampleIngredientsAndRecipes() {
        assertTrue(ingredients.count() >= 15);
        assertTrue(recipes.count() >= 3);
        assertTrue(recipes.existsByTitle("Classic Pancakes"));
        assertTrue(recipes.existsByTitle("Spaghetti Bolognese"));
        assertTrue(recipes.existsByTitle("Chocolate Hazelnut Pancakes"));
    }

    @Test
    void runningTheSeederAgainDoesNotDuplicateData() throws Exception {
        long courseTypeCount = courseTypes.count();
        long allergenCount = allergens.count();
        long ingredientCount = ingredients.count();
        long recipeCount = recipes.count();

        seeder.run(new DefaultApplicationArguments());

        assertEquals(courseTypeCount, courseTypes.count());
        assertEquals(allergenCount, allergens.count());
        assertEquals(ingredientCount, ingredients.count());
        assertEquals(recipeCount, recipes.count());
    }
}
