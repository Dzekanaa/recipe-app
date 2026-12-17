package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slopandfries.backend.dto.CreateRecipeRequest;
import com.slopandfries.backend.dto.CreateRecipeRequest.IngredientRequest;
import com.slopandfries.backend.dto.CreateRecipeRequest.OriginRequest;
import com.slopandfries.backend.dto.CreateRecipeRequest.StepRequest;
import com.slopandfries.backend.dto.GeocodingResultDto;
import com.slopandfries.backend.dto.RecipeDetailsDto;
import com.slopandfries.backend.model.*;
import com.slopandfries.backend.repository.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RecipeServiceTests {

    @Mock
    private RecipeRepository recipes;
    @Mock
    private UserRepository users;
    @Mock
    private CourseTypeRepository courseTypes;
    @Mock
    private MealTypeRepository mealTypes;
    @Mock
    private DietTypeRepository dietTypes;
    @Mock
    private IngredientRepository ingredients;
    @Mock
    private RecipeMediaStorage media;
    @Mock
    private GeocodingService geocoding;

    @InjectMocks
    private RecipeService service;

    private final MockMultipartFile mainPhoto =
            new MockMultipartFile("mainPhoto", "pie.jpg", "image/jpeg", new byte[] {1});

    @Test
    void createSavesRecipeWithAuthorStepsIngredientsAndAllergens() {
        User ana = user();
        ana.setRegion(RegionCatalog.byCode("RS-VO").orElseThrow().toRegion());
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        stubLookups();
        when(ingredients.findAllById(List.of(10L, 11L))).thenReturn(List.of(flour(), milk()));
        when(media.storePhoto(mainPhoto)).thenReturn("main.jpg");
        when(recipes.save(any(Recipe.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateRecipeRequest request = request(
                List.of(new IngredientRequest(10L, 200.0, UnitOfMeasure.G),
                        new IngredientRequest(11L, null, UnitOfMeasure.ML)),   // "to taste"
                List.of(new StepRequest(" Mix ", "Mix everything.", PreparationType.NO_HEAT, null),
                        new StepRequest("Bake", null, PreparationType.BAKE, 30)),
                null);

        RecipeDetailsDto dto = service.create("ana", request, mainPhoto, null, null);

        ArgumentCaptor<Recipe> captor = ArgumentCaptor.forClass(Recipe.class);
        verify(recipes).save(captor.capture());
        Recipe saved = captor.getValue();

        assertThat(saved.getAuthor()).isSameAs(ana);
        assertThat(saved.getAuthorRegion().getName()).isEqualTo("Vojvodina");
        assertThat(saved.getAuthorRegion()).isNotSameAs(ana.getRegion()); // a copy, not the user's object
        assertThat(saved.getSteps()).extracting(Step::getStepNumber).containsExactly(1, 2);
        assertThat(saved.getSteps().getFirst().getTitle()).isEqualTo("Mix");
        assertThat(saved.getIngredients()).extracting(RecipeIngredient::getUnit)
                .containsExactly(UnitOfMeasure.G, UnitOfMeasure.ML);
        assertThat(saved.getOrigin()).isNull();

        assertThat(dto.mainPhotoUrl()).isEqualTo("/api/files/recipe-media/main.jpg");
        assertThat(dto.allergens()).containsExactly("Gluten", "Milk");
        assertThat(dto.author().username()).isEqualTo("ana");
    }

    @Test
    void createGeocodesOriginWithoutCoordinates() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user()));
        stubLookups();
        when(ingredients.findAllById(List.of(10L))).thenReturn(List.of(flour()));
        when(geocoding.locate("Italy", null, "Bologna")).thenReturn(Optional.of(
                new GeocodingResultDto("Bologna, Italy", "Italy", "Emilia-Romagna", "Bologna", 44.49, 11.34)));
        when(media.storePhoto(mainPhoto)).thenReturn("main.jpg");
        when(recipes.save(any(Recipe.class))).thenAnswer(inv -> inv.getArgument(0));

        RecipeDetailsDto dto = service.create("ana",
                request(oneIngredient(), oneStep(), new OriginRequest(" Italy ", "", "Bologna", null, null)),
                mainPhoto, null, null);

        assertThat(dto.origin().country()).isEqualTo("Italy");
        assertThat(dto.origin().region()).isNull();
        assertThat(dto.origin().latitude()).isEqualTo(44.49);
        assertThat(dto.origin().longitude()).isEqualTo(11.34);
    }

    @Test
    void createKeepsCoordinatesChosenInTheForm() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user()));
        stubLookups();
        when(ingredients.findAllById(List.of(10L))).thenReturn(List.of(flour()));
        when(media.storePhoto(mainPhoto)).thenReturn("main.jpg");
        when(recipes.save(any(Recipe.class))).thenAnswer(inv -> inv.getArgument(0));

        RecipeDetailsDto dto = service.create("ana",
                request(oneIngredient(), oneStep(), new OriginRequest("Serbia", null, "Novi Sad", 45.25, 19.84)),
                mainPhoto, null, null);

        assertThat(dto.origin().latitude()).isEqualTo(45.25);
        verify(geocoding, never()).locate(any(), any(), any());
    }

    @Test
    void createStoresAdditionalPhotosAndVideo() {
        MockMultipartFile extra = new MockMultipartFile("photos", "b.png", "image/png", new byte[] {2});
        MockMultipartFile video = new MockMultipartFile("video", "v.mp4", "video/mp4", new byte[] {3});
        when(users.findByUsername("ana")).thenReturn(Optional.of(user()));
        stubLookups();
        when(ingredients.findAllById(List.of(10L))).thenReturn(List.of(flour()));
        when(media.storePhoto(mainPhoto)).thenReturn("main.jpg");
        when(media.storePhoto(extra)).thenReturn("extra.png");
        when(media.storeVideo(video)).thenReturn("clip.mp4");
        when(recipes.save(any(Recipe.class))).thenAnswer(inv -> inv.getArgument(0));

        RecipeDetailsDto dto = service.create("ana", request(oneIngredient(), oneStep(), null),
                mainPhoto, List.of(extra), video);

        assertThat(dto.photoUrls()).containsExactly("/api/files/recipe-media/extra.png");
        assertThat(dto.videoUrl()).isEqualTo("/api/files/recipe-media/clip.mp4");
    }

    // ------------------------------------------------------------- rejections

    @Test
    void createRejectsMissingDurationForHeatStep() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user()));

        CreateRecipeRequest request = request(oneIngredient(),
                List.of(new StepRequest("Fry", null, PreparationType.FRY, null)), null);

        assertStatus(() -> service.create("ana", request, mainPhoto, null, null), HttpStatus.BAD_REQUEST);
        verify(media, never()).storePhoto(any());
        verify(recipes, never()).save(any());
    }

    @Test
    void createRejectsMissingMainPhoto() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user()));

        assertStatus(() -> service.create("ana", request(oneIngredient(), oneStep(), null), null, null, null),
                HttpStatus.BAD_REQUEST);
        verify(recipes, never()).save(any());
    }

    @Test
    void createRejectsTheSameIngredientTwice() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user()));
        stubLookups();

        CreateRecipeRequest request = request(
                List.of(new IngredientRequest(10L, 100.0, UnitOfMeasure.G),
                        new IngredientRequest(10L, 50.0, UnitOfMeasure.G)),
                oneStep(), null);

        assertStatus(() -> service.create("ana", request, mainPhoto, null, null), HttpStatus.BAD_REQUEST);
        verify(media, never()).storePhoto(any());
    }

    @Test
    void createRejectsUnknownIngredient() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user()));
        stubLookups();
        when(ingredients.findAllById(List.of(10L))).thenReturn(List.of());

        assertStatus(() -> service.create("ana", request(oneIngredient(), oneStep(), null), mainPhoto, null, null),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void createRejectsUnknownCourseType() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user()));
        when(courseTypes.findById(1L)).thenReturn(Optional.empty());

        assertStatus(() -> service.create("ana", request(oneIngredient(), oneStep(), null), mainPhoto, null, null),
                HttpStatus.BAD_REQUEST);
    }

    @Test
    void createRejectsDeletedAccount() {
        when(users.findByUsername(anyString())).thenReturn(Optional.empty());

        assertStatus(() -> service.create("ghost", request(oneIngredient(), oneStep(), null), mainPhoto, null, null),
                HttpStatus.UNAUTHORIZED);
    }

    @Test
    void getUnknownRecipeIsNotFound() {
        when(recipes.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> service.get(99L), HttpStatus.NOT_FOUND);
    }

    // ---------------------------------------------------------------- helpers

    private void stubLookups() {
        CourseType course = new CourseType("Dessert");
        course.setId(1L);
        MealType meal = new MealType("Cake");
        meal.setId(2L);
        DietType diet = new DietType("Vegetarian");
        diet.setId(3L);
        when(courseTypes.findById(1L)).thenReturn(Optional.of(course));
        when(mealTypes.findById(2L)).thenReturn(Optional.of(meal));
        when(dietTypes.findById(3L)).thenReturn(Optional.of(diet));
    }

    private static CreateRecipeRequest request(List<IngredientRequest> ingredients, List<StepRequest> steps,
                                               OriginRequest origin) {
        return new CreateRecipeRequest("  Apple pie ", 8, 95, null, 1L, 2L, 3L, " ", origin, ingredients, steps);
    }

    private static List<IngredientRequest> oneIngredient() {
        return List.of(new IngredientRequest(10L, 200.0, UnitOfMeasure.G));
    }

    private static List<StepRequest> oneStep() {
        return List.of(new StepRequest("Bake", "Bake until golden.", PreparationType.BAKE, 45));
    }

    private static Ingredient flour() {
        return ingredient(10L, "Flour", UnitOfMeasure.G, "Gluten");
    }

    private static Ingredient milk() {
        return ingredient(11L, "Milk", UnitOfMeasure.ML, "Milk");
    }

    private static Ingredient ingredient(Long id, String name, UnitOfMeasure unit, String allergen) {
        Ingredient ingredient = new Ingredient();
        ingredient.setId(id);
        ingredient.setName(name);
        ingredient.setUnit(unit);
        ingredient.setCategory(new IngredientCategory("Test"));
        ingredient.getAllergens().add(new Allergen(allergen));
        return ingredient;
    }

    private static User user() {
        User user = new User();
        user.setId(1L);
        user.setUsername("ana");
        user.setEmail("ana@example.com");
        user.setPassword("x");
        user.setRole(Role.USER);
        user.setEnabled(true);
        return user;
    }

    private static void assertStatus(Runnable call, HttpStatus status) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(status));
    }
}
