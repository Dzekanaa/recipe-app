package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.CreateRecipeRequest;
import com.slopandfries.backend.dto.CreateRecipeRequest.IngredientRequest;
import com.slopandfries.backend.dto.CreateRecipeRequest.OriginRequest;
import com.slopandfries.backend.dto.CreateRecipeRequest.StepRequest;
import com.slopandfries.backend.dto.LookupDto;
import com.slopandfries.backend.dto.RecipeDetailsDto;
import com.slopandfries.backend.dto.RecipeSummaryDto;
import com.slopandfries.backend.dto.RecipeDetailsDto.AuthorDto;
import com.slopandfries.backend.dto.RecipeDetailsDto.IngredientLineDto;
import com.slopandfries.backend.dto.RecipeDetailsDto.OriginDto;
import com.slopandfries.backend.dto.RecipeDetailsDto.StepDto;
import com.slopandfries.backend.model.Allergen;
import com.slopandfries.backend.model.Cuisine;
import com.slopandfries.backend.model.Ingredient;
import com.slopandfries.backend.model.LookupEntity;
import com.slopandfries.backend.model.Photo;
import com.slopandfries.backend.model.Recipe;
import com.slopandfries.backend.model.RecipeIngredient;
import com.slopandfries.backend.model.Region;
import com.slopandfries.backend.model.Step;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.CourseTypeRepository;
import com.slopandfries.backend.repository.DietTypeRepository;
import com.slopandfries.backend.repository.IngredientRepository;
import com.slopandfries.backend.repository.MealTypeRepository;
import com.slopandfries.backend.repository.RecipeRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class RecipeService {

    public static final int MAX_ADDITIONAL_PHOTOS = 10;

    private final RecipeRepository recipes;
    private final UserRepository users;
    private final CourseTypeRepository courseTypes;
    private final MealTypeRepository mealTypes;
    private final DietTypeRepository dietTypes;
    private final IngredientRepository ingredients;
    private final RecipeMediaStorage media;
    private final GeocodingService geocoding;

    @Transactional
    public RecipeDetailsDto create(String username, CreateRecipeRequest request, MultipartFile mainPhoto,
                                   List<MultipartFile> photos, MultipartFile video) {
        User author = currentUser(username);

        // 1) everything that does not need the files is checked first,
        //    so nothing is written to disk for an invalid request
        if (mainPhoto == null || mainPhoto.isEmpty()) {
            throw badRequest("Add a main photo of the recipe.");
        }
        List<MultipartFile> extraPhotos = photos == null ? List.of()
                : photos.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (extraPhotos.size() > MAX_ADDITIONAL_PHOTOS) {
            throw badRequest("You can add at most " + MAX_ADDITIONAL_PHOTOS + " additional photos.");
        }
        validateStepDurations(request.steps());

        Recipe recipe = new Recipe();
        recipe.setTitle(request.title().trim());
        recipe.setServings(request.servings());
        recipe.setTotalTime(request.totalTime());
        recipe.setCalories(request.calories());
        recipe.setStory(blankToNull(request.story()));
        recipe.setCourseType(courseTypes.findById(request.courseTypeId())
                .orElseThrow(() -> missingLookup("course type")));
        recipe.setMealType(mealTypes.findById(request.mealTypeId())
                .orElseThrow(() -> missingLookup("meal type")));
        recipe.setDietType(dietTypes.findById(request.dietTypeId())
                .orElseThrow(() -> missingLookup("diet type")));
        recipe.setAuthor(author);
        // a copy: changing the profile region later must not move already published recipes
        recipe.setAuthorRegion(copyOf(author.getRegion()));
        addIngredients(recipe, request.ingredients());
        addSteps(recipe, request.steps());
        recipe.setOrigin(resolveOrigin(request.origin()));

        // 2) files last; if anything fails from here on, the files already stored are removed again
        List<String> storedFiles = new ArrayList<>();
        deleteOnRollback(storedFiles);

        recipe.setMainPhoto(newPhoto(track(storedFiles, media.storePhoto(mainPhoto))));
        for (MultipartFile file : extraPhotos) {
            recipe.getAdditionalPhotos().add(newPhoto(track(storedFiles, media.storePhoto(file))));
        }
        if (video != null && !video.isEmpty()) {
            recipe.setVideoUrl(RecipeMediaStorage.URL_PREFIX + track(storedFiles, media.storeVideo(video)));
        }

        return toDto(recipes.save(recipe));
    }

    @Transactional(readOnly = true)
    public RecipeDetailsDto get(Long id) {
        return recipes.findById(id).map(RecipeService::toDto).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe with id " + id + " does not exist."));
    }

    @Transactional(readOnly = true)
    public List<RecipeSummaryDto> mine(String username) {
        return recipes.findAllByAuthorUsernameOrderByCreatedAtDesc(username).stream()
                .map(r -> new RecipeSummaryDto(r.getId(), r.getTitle(),
                        r.getMainPhoto() == null ? null : r.getMainPhoto().getUrl(),
                        r.getTotalTime(), r.getServings(), r.getCalories(), null))
                .toList();
    }

    @Transactional
    public RecipeDetailsDto update(String username, Long id, CreateRecipeRequest request) {
        Recipe recipe = ownedRecipe(username, id);
        validateStepDurations(request.steps());
        recipe.setTitle(request.title().trim());
        recipe.setServings(request.servings());
        recipe.setTotalTime(request.totalTime());
        recipe.setCalories(request.calories());
        recipe.setStory(blankToNull(request.story()));
        recipe.setCourseType(courseTypes.findById(request.courseTypeId()).orElseThrow(() -> missingLookup("course type")));
        recipe.setMealType(mealTypes.findById(request.mealTypeId()).orElseThrow(() -> missingLookup("meal type")));
        recipe.setDietType(dietTypes.findById(request.dietTypeId()).orElseThrow(() -> missingLookup("diet type")));
        recipe.setOrigin(resolveOrigin(request.origin()));
        recipe.getIngredients().clear();
        recipe.getSteps().clear();
        addIngredients(recipe, request.ingredients());
        addSteps(recipe, request.steps());
        return toDto(recipes.save(recipe));
    }

    @Transactional
    public void delete(String username, Long id) {
        remove(ownedRecipe(username, id));
    }

    // used when an administrator accepts a report; the caller checks the permission
    @Transactional
    public void deleteAsAdmin(Long id) {
        recipes.findById(id).ifPresent(this::remove);
    }

    private void remove(Recipe recipe) {
        List<String> files = new ArrayList<>();
        if (recipe.getMainPhoto() != null) files.add(fileName(recipe.getMainPhoto().getUrl()));
        recipe.getAdditionalPhotos().forEach(photo -> files.add(fileName(photo.getUrl())));
        recipe.getSteps().forEach(step -> step.getPhotos().forEach(photo -> files.add(fileName(photo.getUrl()))));
        if (recipe.getVideoUrl() != null) files.add(fileName(recipe.getVideoUrl()));
        recipes.removeFromFavorites(recipe.getId());
        recipes.detachModifications(recipe.getId());
        recipes.detachCommentReplies(recipe.getId());
        recipes.deleteComments(recipe.getId());
        recipes.delete(recipe);
        // File removal happens after the database transaction commits.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { files.forEach(media::delete); }
            });
        }
    }

    private Recipe ownedRecipe(String username, Long id) {
        Recipe recipe = recipes.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Recipe with id " + id + " does not exist."));
        if (recipe.getAuthor() == null || !recipe.getAuthor().getUsername().equals(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the recipe author can perform this action.");
        }
        return recipe;
    }

    private static String fileName(String url) {
        if (url == null || !url.startsWith(RecipeMediaStorage.URL_PREFIX)) return null;
        return url.substring(RecipeMediaStorage.URL_PREFIX.length());
    }

    // Allergens of a recipe = all allergens of its ingredients (not stored, always calculated).
    public static List<String> allergensOf(Collection<RecipeIngredient> items) {
        return items.stream()
                .flatMap(item -> item.getIngredient().getAllergens().stream())
                .map(Allergen::getName)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();
    }

    // ------------------------------------------------------------- validation

    private static void validateStepDurations(List<StepRequest> steps) {
        for (int i = 0; i < steps.size(); i++) {
            StepRequest step = steps.get(i);
            if (step.preparationType().requiresDuration() && step.duration() == null) {
                throw badRequest("Step " + (i + 1) + " (\"" + step.title().trim()
                        + "\"): enter how many minutes it takes.");
            }
        }
    }

    // ---------------------------------------------------------------- building

    private void addIngredients(Recipe recipe, List<IngredientRequest> lines) {
        List<Long> ids = lines.stream().map(IngredientRequest::ingredientId).toList();
        if (new HashSet<>(ids).size() != ids.size()) {
            throw badRequest("Each ingredient can be added only once. Change its quantity instead.");
        }
        Map<Long, Ingredient> found = ingredients.findAllById(ids).stream()
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));

        for (IngredientRequest line : lines) {
            Ingredient ingredient = found.get(line.ingredientId());
            if (ingredient == null) {
                throw badRequest("One of the selected ingredients does not exist anymore. "
                        + "Refresh the page and choose again.");
            }
            RecipeIngredient item = new RecipeIngredient();
            item.setRecipe(recipe);
            item.setIngredient(ingredient);
            item.setQuantity(line.quantity());
            item.setUnit(line.unit());
            recipe.getIngredients().add(item);
        }
    }

    // step numbers follow the order in the request: 1, 2, 3...
    private static void addSteps(Recipe recipe, List<StepRequest> lines) {
        for (int i = 0; i < lines.size(); i++) {
            StepRequest line = lines.get(i);
            Step step = new Step();
            step.setRecipe(recipe);
            step.setStepNumber(i + 1);
            step.setTitle(line.title().trim());
            step.setDescription(blankToNull(line.description()));
            step.setPreparationType(line.preparationType());
            step.setDuration(line.duration());
            recipe.getSteps().add(step);
        }
    }

    // Coordinates chosen in the form are used as they are; otherwise the names are geocoded.
    // If geocoding fails the origin is still saved, just without a map position.
    private Cuisine resolveOrigin(OriginRequest origin) {
        if (origin == null) return null;
        String country = blankToNull(origin.country());
        String region = blankToNull(origin.region());
        String city = blankToNull(origin.city());
        if (country == null && region == null && city == null) return null;

        Cuisine cuisine = new Cuisine();
        cuisine.setCountry(country);
        cuisine.setRegion(region);
        cuisine.setCity(city);
        if (origin.latitude() != null && origin.longitude() != null) {
            cuisine.setLatitude(origin.latitude());
            cuisine.setLongitude(origin.longitude());
        } else {
            geocoding.locate(country, region, city).ifPresent(place -> {
                cuisine.setLatitude(place.latitude());
                cuisine.setLongitude(place.longitude());
            });
        }
        return cuisine;
    }

    private static Region copyOf(Region region) {
        if (region == null) return null;
        Region copy = new Region();
        copy.setCountry(region.getCountry());
        copy.setName(region.getName());
        copy.setLatitude(region.getLatitude());
        copy.setLongitude(region.getLongitude());
        return copy;
    }

    private static Photo newPhoto(String storedName) {
        Photo photo = new Photo();
        photo.setUrl(RecipeMediaStorage.URL_PREFIX + storedName);
        return photo;
    }

    private static String track(List<String> storedFiles, String name) {
        storedFiles.add(name);
        return name;
    }

    // same idea as in ProfileService: keep disk and database in sync
    private void deleteOnRollback(List<String> storedFiles) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return; // e.g. unit test
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != STATUS_COMMITTED) storedFiles.forEach(media::delete);
            }
        });
    }

    // ---------------------------------------------------------------- mapping

    private static RecipeDetailsDto toDto(Recipe r) {
        return new RecipeDetailsDto(
                r.getId(),
                r.getTitle(),
                lookup(r.getCourseType()),
                lookup(r.getMealType()),
                lookup(r.getDietType()),
                r.getServings(),
                r.getTotalTime(),
                r.getCalories(),
                r.getStory(),
                r.getMainPhoto() == null ? null : r.getMainPhoto().getUrl(),
                r.getAdditionalPhotos().stream().map(Photo::getUrl).toList(),
                r.getVideoUrl(),
                origin(r.getOrigin()),
                RegionCatalog.toDto(r.getAuthorRegion()),
                r.getAuthor() == null ? null : new AuthorDto(r.getAuthor().getId(), r.getAuthor().getUsername()),
                r.getCreatedAt(),
                r.getIngredients().stream()
                        .map(i -> new IngredientLineDto(i.getIngredient().getId(), i.getIngredient().getName(),
                                i.getQuantity(), i.getUnit()))
                        .toList(),
                r.getSteps().stream()
                        .map(s -> new StepDto(s.getStepNumber(), s.getTitle(), s.getDescription(),
                                s.getPreparationType(), s.getDuration()))
                        .toList(),
                allergensOf(r.getIngredients()));
    }

    private static LookupDto lookup(LookupEntity entity) {
        return entity == null ? null : new LookupDto(entity.getId(), entity.getName());
    }

    private static OriginDto origin(Cuisine c) {
        return c == null ? null
                : new OriginDto(c.getCountry(), c.getRegion(), c.getCity(), c.getLatitude(), c.getLongitude());
    }

    // ---------------------------------------------------------------- helpers

    private User currentUser(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Your account no longer exists. Please sign in again."));
    }

    private static ResponseStatusException missingLookup(String what) {
        return badRequest("The selected " + what + " does not exist anymore. Refresh the page and choose again.");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
