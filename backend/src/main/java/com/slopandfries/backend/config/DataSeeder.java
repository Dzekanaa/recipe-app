package com.slopandfries.backend.config;

import com.slopandfries.backend.model.*;
import com.slopandfries.backend.repository.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Loads the initial data on application start.
// Safe to run on every start: every value is created only if it does not exist yet.
// Can be switched off with app.seed.enabled=false.

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements ApplicationRunner {

    public static final List<String> COURSE_TYPES = List.of(
            "Breakfast", "Lunch", "Dinner", "Main course", "Appetizer", "Salad", "Dessert", "Drink");

    public static final List<String> MEAL_TYPES = List.of(
            "Soup", "Stew", "Pasta", "Pizza", "Sandwich", "Burger", "Risotto", "Meat dish",
            "Fish dish", "Vegetable dish", "Bakery product", "Cake", "Torte", "Pancakes");

    public static final List<String> DIET_TYPES = List.of(
            "Vegetarian", "Vegan", "Fasting", "Non-fasting", "Chrono", "Pescatarian");

    public static final List<String> INGREDIENT_CATEGORIES = List.of(
            "Vegetables", "Fruits", "Meat", "Fish", "Dairy", "Grains", "Spices", "Nuts");

    // the 14 allergens defined by EU regulation 1169/2011
    public static final List<String> ALLERGENS = List.of(
            "Gluten", "Crustaceans", "Eggs", "Fish", "Peanuts", "Soy", "Milk", "Tree nuts",
            "Celery", "Mustard", "Sesame", "Sulphites", "Lupin", "Molluscs");

    private final CourseTypeRepository courseTypes;
    private final MealTypeRepository mealTypes;
    private final DietTypeRepository dietTypes;
    private final IngredientCategoryRepository categories;
    private final AllergenRepository allergens;
    private final IngredientRepository ingredients;
    private final RecipeRepository recipes;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedLookups();
        seedIngredients();
        seedRecipes();
    }

    // ---------------------------------------------------------------- lookups

    private void seedLookups() {
        for (String name : COURSE_TYPES) {
            if (!courseTypes.existsByName(name)) courseTypes.save(new CourseType(name));
        }
        for (String name : MEAL_TYPES) {
            if (!mealTypes.existsByName(name)) mealTypes.save(new MealType(name));
        }
        for (String name : DIET_TYPES) {
            if (!dietTypes.existsByName(name)) dietTypes.save(new DietType(name));
        }
        for (String name : INGREDIENT_CATEGORIES) {
            if (!categories.existsByName(name)) categories.save(new IngredientCategory(name));
        }
        for (String name : ALLERGENS) {
            if (!allergens.existsByName(name)) allergens.save(new Allergen(name));
        }
    }

    // ------------------------------------------------------------ ingredients

    private void seedIngredients() {
        ingredient("Flour", "Grains", UnitOfMeasure.G, IngredientType.GENERIC, "Gluten");
        ingredient("Barilla Spaghetti", "Grains", UnitOfMeasure.G, IngredientType.BRANDED, "Gluten");
        ingredient("Milk", "Dairy", UnitOfMeasure.ML, IngredientType.GENERIC, "Milk");
        ingredient("Butter", "Dairy", UnitOfMeasure.G, IngredientType.GENERIC, "Milk");
        ingredient("Parmesan", "Dairy", UnitOfMeasure.G, IngredientType.GENERIC, "Milk");
        // the specification has no separate category for eggs, the admin can add one later
        ingredient("Eggs", "Dairy", UnitOfMeasure.PIECE, IngredientType.GENERIC, "Eggs");
        ingredient("Ground beef", "Meat", UnitOfMeasure.G, IngredientType.GENERIC);
        ingredient("Salmon fillet", "Fish", UnitOfMeasure.G, IngredientType.GENERIC, "Fish");
        ingredient("Tomato", "Vegetables", UnitOfMeasure.G, IngredientType.GENERIC);
        ingredient("Onion", "Vegetables", UnitOfMeasure.PIECE, IngredientType.GENERIC);
        ingredient("Apple", "Fruits", UnitOfMeasure.PIECE, IngredientType.GENERIC);
        ingredient("Salt", "Spices", UnitOfMeasure.G, IngredientType.GENERIC);
        ingredient("Black pepper", "Spices", UnitOfMeasure.G, IngredientType.GENERIC);
        ingredient("Peanuts", "Nuts", UnitOfMeasure.G, IngredientType.GENERIC, "Peanuts");
        ingredient("Nutella", "Nuts", UnitOfMeasure.G, IngredientType.BRANDED, "Tree nuts", "Milk");
    }

    private void ingredient(String name, String category, UnitOfMeasure unit, IngredientType type,
                            String... allergenNames) {
        if (ingredients.existsByName(name)) return;

        Ingredient ingredient = new Ingredient();
        ingredient.setName(name);
        ingredient.setCategory(categories.findByName(category).orElseThrow());
        ingredient.setUnit(unit);
        ingredient.setType(type);
        for (String allergenName : allergenNames) {
            ingredient.getAllergens().add(allergens.findByName(allergenName).orElseThrow());
        }
        ingredients.save(ingredient);
    }

    // ---------------------------------------------------------------- recipes

    private void seedRecipes() {
        Recipe classic = recipes.findByTitle("Classic Pancakes").orElseGet(this::createClassicPancakes);

        if (!recipes.existsByTitle("Spaghetti Bolognese")) {
            createSpaghettiBolognese();
        }
        if (!recipes.existsByTitle("Chocolate Hazelnut Pancakes")) {
            createHazelnutPancakes(classic);
        }
    }

    private Recipe createClassicPancakes() {
        Recipe recipe = newRecipe("Classic Pancakes", "Breakfast", "Pancakes", "Vegetarian", 4, 40,
                "classic-pancakes");
        recipe.setCalories(220);
        recipe.setStory("A simple everyday pancake recipe that works for breakfast or dessert.");

        addIngredient(recipe, ingredient("Flour"), 200.0);
        addIngredient(recipe, ingredient("Milk"), 400.0);
        addIngredient(recipe, ingredient("Eggs"), 2.0);
        addIngredient(recipe, ingredient("Butter"), 20.0);
        addIngredient(recipe, ingredient("Salt"), null); // "salt to taste"

        addStep(recipe, 1, "Prepare the batter",
                "Mix the flour, eggs and milk until the batter is smooth.", PreparationType.NO_HEAT, 5);
        addStep(recipe, 2, "Rest the batter",
                "Leave the batter to rest for 20 minutes.", PreparationType.NO_HEAT, 20);
        addStep(recipe, 3, "Fry the pancakes",
                "Fry the pancakes in a buttered pan until golden on both sides.", PreparationType.FRY, 15);

        return recipes.save(recipe);
    }

    private void createSpaghettiBolognese() {
        Recipe recipe = newRecipe("Spaghetti Bolognese", "Main course", "Pasta", "Non-fasting", 4, 60,
                "spaghetti-bolognese");
        recipe.setCalories(650);
        recipe.setStory("Inspired by the classic Italian ragu from Bologna.");

        Cuisine origin = new Cuisine();
        origin.setCountry("Italy");
        origin.setRegion("Emilia-Romagna");
        origin.setCity("Bologna");
        origin.setLatitude(44.4949);
        origin.setLongitude(11.3426);
        recipe.setOrigin(origin);

        addIngredient(recipe, ingredient("Barilla Spaghetti"), 400.0);
        addIngredient(recipe, ingredient("Ground beef"), 500.0);
        addIngredient(recipe, ingredient("Tomato"), 400.0);
        addIngredient(recipe, ingredient("Onion"), 1.0);
        addIngredient(recipe, ingredient("Parmesan"), 50.0);
        addIngredient(recipe, ingredient("Salt"), null);
        addIngredient(recipe, ingredient("Black pepper"), null);

        addStep(recipe, 1, "Soften the onion",
                "Stew the chopped onion in a pan until soft.", PreparationType.STEW, 10);
        addStep(recipe, 2, "Simmer the sauce",
                "Add the beef and tomatoes and simmer on low heat.", PreparationType.COOK, 40);
        addStep(recipe, 3, "Cook the spaghetti",
                "Boil the spaghetti in salted water until al dente.", PreparationType.COOK, 10);
        addStep(recipe, 4, "Serve",
                "Serve the sauce over the spaghetti and top with grated parmesan.",
                PreparationType.NO_HEAT, null);

        recipes.save(recipe);
    }

    // a modification of an existing recipe (tests the original/modifications relation)
    private void createHazelnutPancakes(Recipe original) {
        Recipe recipe = newRecipe("Chocolate Hazelnut Pancakes", "Dessert", "Pancakes", "Vegetarian", 4, 45,
                "hazelnut-pancakes");
        recipe.setOriginalRecipe(original);
        recipe.setModificationNote("Added a chocolate hazelnut filling.");

        for (Step step : original.getSteps()) {
            addStep(recipe, step.getStepNumber(), step.getTitle(), step.getDescription(),
                    step.getPreparationType(), step.getDuration());
        }
        addStep(recipe, 4, "Add the filling",
                "Spread the hazelnut spread on each pancake and fold.", PreparationType.NO_HEAT, 5);

        for (RecipeIngredient item : original.getIngredients()) {
            addIngredient(recipe, item.getIngredient(), item.getQuantity());
        }
        addIngredient(recipe, ingredient("Nutella"), 100.0);

        recipes.save(recipe);
    }

    // ---------------------------------------------------------------- helpers

    private Recipe newRecipe(String title, String courseType, String mealType, String dietType,
                             int servings, int totalTime, String photoSeed) {
        Recipe recipe = new Recipe();
        recipe.setTitle(title);
        recipe.setCourseType(courseTypes.findByName(courseType).orElseThrow());
        recipe.setMealType(mealTypes.findByName(mealType).orElseThrow());
        recipe.setDietType(dietTypes.findByName(dietType).orElseThrow());
        recipe.setServings(servings);
        recipe.setTotalTime(totalTime);

        Photo photo = new Photo();
        photo.setUrl("https://picsum.photos/seed/" + photoSeed + "/800/600");
        recipe.setMainPhoto(photo);
        return recipe;
    }

    private Ingredient ingredient(String name) {
        return ingredients.findByName(name).orElseThrow();
    }

    private void addIngredient(Recipe recipe, Ingredient ingredient, Double quantity) {
        RecipeIngredient item = new RecipeIngredient();
        item.setRecipe(recipe);
        item.setIngredient(ingredient);
        item.setQuantity(quantity);
        item.setUnit(ingredient.getUnit());
        recipe.getIngredients().add(item);
    }

    private void addStep(Recipe recipe, int stepNumber, String title, String description,
                         PreparationType preparationType, Integer duration) {
        Step step = new Step();
        step.setRecipe(recipe);
        step.setStepNumber(stepNumber);
        step.setTitle(title);
        step.setDescription(description);
        step.setPreparationType(preparationType);
        step.setDuration(duration);
        recipe.getSteps().add(step);
    }
}
