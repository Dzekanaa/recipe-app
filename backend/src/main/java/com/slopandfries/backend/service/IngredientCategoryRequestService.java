package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.CategoryRequestDto;
import com.slopandfries.backend.dto.CreateCategoryRequest;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.dto.RejectCategoryRequest;
import com.slopandfries.backend.model.Ingredient;
import com.slopandfries.backend.model.IngredientCategory;
import com.slopandfries.backend.model.IngredientCategoryRequest;
import com.slopandfries.backend.model.NotificationType;
import com.slopandfries.backend.model.RequestStatus;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.IngredientCategoryRepository;
import com.slopandfries.backend.repository.IngredientCategoryRequestRepository;
import com.slopandfries.backend.repository.IngredientRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class IngredientCategoryRequestService {

    public static final int MAX_PAGE_SIZE = 100;

    private final IngredientCategoryRequestRepository requests;
    private final UserRepository users;
    private final IngredientRepository ingredients;
    private final IngredientCategoryRepository categories;
    private final NotificationService notifications;

    // ------------------------------------------------------------------- user

    @Transactional
    public CategoryRequestDto submit(String username, CreateCategoryRequest body) {
        User author = users.findByUsername(username).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Your account no longer exists. Please sign in again."));
        Ingredient ingredient = ingredients.findById(body.ingredientId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "The chosen ingredient does not exist. Refresh the page and try again."));

        String name = normalize(body.suggestedCategoryName());
        if (name.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter the name of the new category.");
        }

        categories.findAll().stream()
        .filter(c -> sameName(c.getName(), name))
        .findFirst()
        .ifPresent(existing -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "The category \"" + existing.getName() + "\" already exists. "
                            + "Ask for a category with a different name.");
        });

        if (requests.existsByAuthorIdAndIngredientIdAndSuggestedCategoryNameIgnoreCaseAndStatus(
                author.getId(), ingredient.getId(), name, RequestStatus.PENDING)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You have already asked for the category \"" + name + "\" for \"" + ingredient.getName()
                            + "\". Wait until an administrator decides.");
        }

        IngredientCategoryRequest request = new IngredientCategoryRequest();
        request.setAuthor(author);
        request.setIngredient(ingredient);
        request.setSuggestedCategoryName(name);
        request.setExplanation(blankToNull(body.explanation()));
        IngredientCategoryRequest saved = requests.save(request);

        notifications.sendToAdmins(NotificationType.CATEGORY_REQUEST_SUBMITTED,
                author.getUsername() + " asked for a new ingredient category \"" + name + "\" for \""
                        + ingredient.getName() + "\".",
                saved.getId(), author);
        return toDto(saved);
    }

    // ------------------------------------------------------------------ admin

    // status: PENDING | ACCEPTED | REJECTED | ALTERNATIVE_PROPOSED, empty = all
    @Transactional(readOnly = true)
    public PageResponse<CategoryRequestDto> search(String status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));
        RequestStatus filter = parseStatus(status);
        Page<IngredientCategoryRequest> result = filter == null
                ? requests.findAll(pageable)
                : requests.findByStatus(filter, pageable);
        return PageResponse.from(result.map(this::toDto));
    }

    // creates the suggested category (or reuses one with the same name) and moves the ingredient to it
    @Transactional
    public CategoryRequestDto accept(Long id) {
        IngredientCategoryRequest request = pending(id);
        String name = request.getSuggestedCategoryName();
        IngredientCategory category = categories.findByNameIgnoreCase(name)
                .orElseGet(() -> categories.save(new IngredientCategory(name)));

        Ingredient ingredient = request.getIngredient();
        ingredient.setCategory(category);
        decide(request, RequestStatus.ACCEPTED);

        notifications.send(request.getAuthor(), NotificationType.CATEGORY_REQUEST_DECISION,
                "Your request for the new category \"" + name + "\" was accepted. \"" + ingredient.getName()
                        + "\" is now in \"" + category.getName() + "\".",
                request.getId());
        return toDto(request);
    }

    // without an alternative: plain rejection, nothing else changes;
    // with one: the ingredient is moved to that existing category
    @Transactional
    public CategoryRequestDto reject(Long id, RejectCategoryRequest body) {
        IngredientCategoryRequest request = pending(id);
        Ingredient ingredient = request.getIngredient();
        Long alternativeId = body == null ? null : body.alternativeCategoryId();
        String message = "Your request for the new category \"" + request.getSuggestedCategoryName()
                + "\" for \"" + ingredient.getName() + "\" was rejected.";

        if (alternativeId == null) {
            decide(request, RequestStatus.REJECTED);
        } else {
            IngredientCategory alternative = categories.findById(alternativeId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "The chosen category does not exist. Refresh the page and try again."));
            ingredient.setCategory(alternative);
            request.setProposedCategory(alternative);
            decide(request, RequestStatus.ALTERNATIVE_PROPOSED);
            message += " An administrator put it in the existing category \"" + alternative.getName()
                    + "\" instead.";
        }

        notifications.send(request.getAuthor(), NotificationType.CATEGORY_REQUEST_DECISION, message,
                request.getId());
        return toDto(request);
    }

    // ---------------------------------------------------------------- helpers

    private IngredientCategoryRequest pending(Long id) {
        IngredientCategoryRequest request = requests.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Category request with id " + id + " does not exist."));
        if (!request.isPending()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This request has already been decided. Refresh the page.");
        }
        return request;
    }

    private static void decide(IngredientCategoryRequest request, RequestStatus status) {
        request.setStatus(status);
        request.setDecidedAt(LocalDateTime.now());
    }

    private CategoryRequestDto toDto(IngredientCategoryRequest r) {
        Ingredient ingredient = r.getIngredient();
        return new CategoryRequestDto(
                r.getId(),
                r.getAuthor().getUsername(),
                ingredient.getId(),
                ingredient.getName(),
                ingredient.getCategory().getName(),
                r.getSuggestedCategoryName(),
                r.getExplanation(),
                r.getStatus(),
                r.getCreatedAt(),
                r.getDecidedAt(),
                r.getProposedCategory() == null ? null : r.getProposedCategory().getName());
    }

    private static RequestStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return RequestStatus.valueOf(status.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown request status: " + status);
        }
    }

    // same category name, ignoring case and singular/plural: Fruit = Fruits, Dish = Dishes, Berry = Berries
    static boolean sameName(String a, String b) {
        String x = a.trim().toLowerCase(Locale.ROOT);
        String y = b.trim().toLowerCase(Locale.ROOT);
        return x.equals(y) || isPluralOf(x, y) || isPluralOf(y, x);
    }

    private static boolean isPluralOf(String singular, String plural) {
        return plural.equals(singular + "s")
                || plural.equals(singular + "es")
                || (singular.endsWith("y") && plural.equals(singular.substring(0, singular.length() - 1) + "ies"));
    }

    // same rule as lookup names: "  Eggs   and poultry " -> "Eggs and poultry"
    private static String normalize(String name) {
        return name == null ? "" : name.trim().replaceAll("\\s+", " ");
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
