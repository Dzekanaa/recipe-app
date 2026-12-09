package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.slopandfries.backend.dto.CategoryRequestDto;
import com.slopandfries.backend.dto.CreateCategoryRequest;
import com.slopandfries.backend.dto.RejectCategoryRequest;
import com.slopandfries.backend.model.Ingredient;
import com.slopandfries.backend.model.IngredientCategory;
import com.slopandfries.backend.model.IngredientCategoryRequest;
import com.slopandfries.backend.model.NotificationType;
import com.slopandfries.backend.model.RequestStatus;
import com.slopandfries.backend.model.Role;
import com.slopandfries.backend.model.UnitOfMeasure;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.IngredientCategoryRepository;
import com.slopandfries.backend.repository.IngredientCategoryRequestRepository;
import com.slopandfries.backend.repository.IngredientRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.util.Optional;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class IngredientCategoryRequestServiceTests {

    @Mock
    private IngredientCategoryRequestRepository requests;
    @Mock
    private UserRepository users;
    @Mock
    private IngredientRepository ingredients;
    @Mock
    private IngredientCategoryRepository categories;
    @Mock
    private NotificationService notifications;

    @InjectMocks
    private IngredientCategoryRequestService service;

    // ------------------------------------------------------------------ submit

    @Test
    void submitSavesPendingRequestAndNotifiesAdmins() {
        User ana = user(1L, "ana");
        Ingredient eggs = ingredient(5L, "Eggs", category(2L, "Dairy"));
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(ingredients.findById(5L)).thenReturn(Optional.of(eggs));
        when(requests.save(any())).thenAnswer(inv -> {
            IngredientCategoryRequest r = inv.getArgument(0);
            r.setId(10L);
            return r;
        });

        CategoryRequestDto dto = service.submit("ana",
                new CreateCategoryRequest(5L, "  Eggs   and poultry ", "   "));

        assertThat(dto.status()).isEqualTo(RequestStatus.PENDING);
        assertThat(dto.suggestedCategoryName()).isEqualTo("Eggs and poultry");
        assertThat(dto.explanation()).isNull();
        assertThat(dto.currentCategoryName()).isEqualTo("Dairy");
        verify(notifications).sendToAdmins(eq(NotificationType.CATEGORY_REQUEST_SUBMITTED),
                contains("Eggs and poultry"), eq(10L), eq(ana));
    }

    @Test
    void submitRejectsNameOfExistingCategory() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user(1L, "ana")));
        when(ingredients.findById(5L)).thenReturn(Optional.of(ingredient(5L, "Eggs", category(2L, "Dairy"))));
        when(categories.findAll()).thenReturn(List.of(category(2L, "Dairy")));

        assertStatus(() -> service.submit("ana", new CreateCategoryRequest(5L, "dairy", null)),
                HttpStatus.CONFLICT);
        verify(requests, never()).save(any());
        verifyNoInteractions(notifications);
    }

    @Test
    void submitRejectsSingularOrPluralOfExistingCategory() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user(1L, "ana")));
        when(ingredients.findById(5L)).thenReturn(Optional.of(ingredient(5L, "Apple", category(2L, "Fruits"))));
        when(categories.findAll()).thenReturn(List.of(category(2L, "Fruits")));

        assertStatus(() -> service.submit("ana", new CreateCategoryRequest(5L, "fruit", null)),
                HttpStatus.CONFLICT);
        verify(requests, never()).save(any());
    }

    @Test
    void sameNameIgnoresCaseAndPlural() {
        assertThat(IngredientCategoryRequestService.sameName("Fruit", "Fruits")).isTrue();
        assertThat(IngredientCategoryRequestService.sameName("dishes", "Dish")).isTrue();
        assertThat(IngredientCategoryRequestService.sameName("Berry", "berries")).isTrue();
        assertThat(IngredientCategoryRequestService.sameName("Meat", "Meal")).isFalse();
    }

    @Test
    void submitRejectsUnknownIngredient() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user(1L, "ana")));
        when(ingredients.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> service.submit("ana", new CreateCategoryRequest(99L, "Poultry", null)),
                HttpStatus.BAD_REQUEST);
    }

    // ------------------------------------------------------------------ accept

    @Test
    void acceptCreatesCategoryMovesIngredientAndNotifiesAuthor() {
        IngredientCategoryRequest request = pendingRequest();
        when(requests.findById(10L)).thenReturn(Optional.of(request));
        when(categories.findByNameIgnoreCase("Eggs and poultry")).thenReturn(Optional.empty());
        when(categories.save(any())).thenAnswer(inv -> inv.getArgument(0));

        CategoryRequestDto dto = service.accept(10L);

        assertThat(request.getIngredient().getCategory().getName()).isEqualTo("Eggs and poultry");
        assertThat(request.getStatus()).isEqualTo(RequestStatus.ACCEPTED);
        assertThat(request.getDecidedAt()).isNotNull();
        assertThat(dto.currentCategoryName()).isEqualTo("Eggs and poultry");
        verify(notifications).send(eq(request.getAuthor()), eq(NotificationType.CATEGORY_REQUEST_DECISION),
                contains("accepted"), eq(10L));
    }

    @Test
    void acceptReusesCategoryCreatedInTheMeantime() {
        IngredientCategoryRequest request = pendingRequest();
        IngredientCategory existing = category(7L, "Eggs and Poultry");
        when(requests.findById(10L)).thenReturn(Optional.of(request));
        when(categories.findByNameIgnoreCase("Eggs and poultry")).thenReturn(Optional.of(existing));

        service.accept(10L);

        assertThat(request.getIngredient().getCategory()).isSameAs(existing);
        verify(categories, never()).save(any());
    }

    @Test
    void decidedRequestCannotBeDecidedAgain() {
        IngredientCategoryRequest request = pendingRequest();
        request.setStatus(RequestStatus.ACCEPTED);
        when(requests.findById(10L)).thenReturn(Optional.of(request));

        assertStatus(() -> service.accept(10L), HttpStatus.CONFLICT);
        assertStatus(() -> service.reject(10L, new RejectCategoryRequest(null)), HttpStatus.CONFLICT);
        verifyNoInteractions(notifications);
    }

    // ------------------------------------------------------------------ reject

    @Test
    void rejectWithoutAlternativeKeepsIngredientCategory() {
        IngredientCategoryRequest request = pendingRequest();
        IngredientCategory dairy = request.getIngredient().getCategory();
        when(requests.findById(10L)).thenReturn(Optional.of(request));

        service.reject(10L, new RejectCategoryRequest(null));

        assertThat(request.getStatus()).isEqualTo(RequestStatus.REJECTED);
        assertThat(request.getIngredient().getCategory()).isSameAs(dairy);
        assertThat(request.getProposedCategory()).isNull();
        verify(notifications).send(eq(request.getAuthor()), eq(NotificationType.CATEGORY_REQUEST_DECISION),
                contains("rejected"), eq(10L));
    }

    @Test
    void rejectWithAlternativeMovesIngredientToExistingCategory() {
        IngredientCategoryRequest request = pendingRequest();
        IngredientCategory other = category(3L, "Other");
        when(requests.findById(10L)).thenReturn(Optional.of(request));
        when(categories.findById(3L)).thenReturn(Optional.of(other));

        CategoryRequestDto dto = service.reject(10L, new RejectCategoryRequest(3L));

        assertThat(request.getStatus()).isEqualTo(RequestStatus.ALTERNATIVE_PROPOSED);
        assertThat(request.getIngredient().getCategory()).isSameAs(other);
        assertThat(dto.proposedCategoryName()).isEqualTo("Other");
        verify(notifications).send(eq(request.getAuthor()), eq(NotificationType.CATEGORY_REQUEST_DECISION),
                contains("\"Other\""), eq(10L));
    }

    @Test
    void rejectWithUnknownAlternativeChangesNothing() {
        IngredientCategoryRequest request = pendingRequest();
        when(requests.findById(10L)).thenReturn(Optional.of(request));
        when(categories.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> service.reject(10L, new RejectCategoryRequest(99L)), HttpStatus.BAD_REQUEST);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.PENDING);
        verify(notifications, never()).send(any(), any(), anyString(), any());
    }

    // ----------------------------------------------------------------- helpers

    private static IngredientCategoryRequest pendingRequest() {
        IngredientCategoryRequest request = new IngredientCategoryRequest();
        request.setId(10L);
        request.setAuthor(user(1L, "ana"));
        request.setIngredient(ingredient(5L, "Eggs", category(2L, "Dairy")));
        request.setSuggestedCategoryName("Eggs and poultry");
        return request;
    }

    private static void assertStatus(Runnable call, HttpStatus status) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(status));
    }

    private static User user(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("x");
        user.setRole(Role.USER);
        user.setEnabled(true);
        return user;
    }

    private static IngredientCategory category(Long id, String name) {
        IngredientCategory category = new IngredientCategory(name);
        category.setId(id);
        return category;
    }

    private static Ingredient ingredient(Long id, String name, IngredientCategory category) {
        Ingredient ingredient = new Ingredient();
        ingredient.setId(id);
        ingredient.setName(name);
        ingredient.setCategory(category);
        ingredient.setUnit(UnitOfMeasure.PIECE);
        return ingredient;
    }
}
