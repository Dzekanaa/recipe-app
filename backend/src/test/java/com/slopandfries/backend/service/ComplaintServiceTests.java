package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.slopandfries.backend.dto.ComplaintDto;
import com.slopandfries.backend.dto.CreateComplaintRequest;
import com.slopandfries.backend.model.Complaint;
import com.slopandfries.backend.model.ComplaintReason;
import com.slopandfries.backend.model.ComplaintStatus;
import com.slopandfries.backend.model.ComplaintType;
import com.slopandfries.backend.model.NotificationType;
import com.slopandfries.backend.model.Recipe;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.ComplaintRepository;
import com.slopandfries.backend.repository.RecipeRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ComplaintServiceTests {

    @Mock
    private ComplaintRepository complaints;
    @Mock
    private UserRepository users;
    @Mock
    private RecipeRepository recipes;
    @Mock
    private NotificationService notifications;
    @Mock
    private RecipeService recipeService;

    @InjectMocks
    private ComplaintService service;

    private final User ana = user(1L, "ana");
    private final User marko = user(2L, "marko");

    // ------------------------------------------------------------------ submit

    @Test
    void submitSavesNewComplaintAndNotifiesAdmins() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(recipes.findById(5L)).thenReturn(Optional.of(recipe(marko)));
        when(recipes.existsById(5L)).thenReturn(true);
        when(complaints.save(any())).thenAnswer(inv -> {
            Complaint c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        ComplaintDto dto = service.submit("ana", request(ComplaintType.RECIPE, "   ", true));

        assertThat(dto.status()).isEqualTo(ComplaintStatus.NEW);
        assertThat(dto.reporterUsername()).isEqualTo("ana");
        assertThat(dto.reason()).isEqualTo(ComplaintReason.SPAM);
        assertThat(dto.explanation()).isNull();
        assertThat(dto.imageReported()).isTrue();
        assertThat(dto.createdAt()).isNotNull();
        assertThat(dto.targetTitle()).isEqualTo("Apple pie");
        verify(notifications).sendToAdmins(eq(NotificationType.COMPLAINT_SUBMITTED),
                contains("Apple pie"), eq(10L), eq(ana));
    }

    @Test
    void submitAllowsRecipeWithoutAuthorAndMissingImageFlag() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(recipes.findById(5L)).thenReturn(Optional.of(recipe(null)));
        when(complaints.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ComplaintDto dto = service.submit("ana", request(ComplaintType.RECIPE, " Copied text. ", null));

        assertThat(dto.imageReported()).isFalse();
        assertThat(dto.explanation()).isEqualTo("Copied text.");
    }

    @Test
    void submitRejectsOwnRecipe() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(recipes.findById(5L)).thenReturn(Optional.of(recipe(ana)));

        assertStatus(() -> service.submit("ana", request(ComplaintType.RECIPE, null, false)),
                HttpStatus.FORBIDDEN);
        verify(complaints, never()).save(any());
        verifyNoInteractions(notifications);
    }

    @Test
    void submitRejectsSecondComplaintWhileFirstIsNew() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(recipes.findById(5L)).thenReturn(Optional.of(recipe(marko)));
        when(complaints.existsByReporterIdAndTypeAndTargetIdAndStatus(
                1L, ComplaintType.RECIPE, 5L, ComplaintStatus.NEW)).thenReturn(true);

        assertStatus(() -> service.submit("ana", request(ComplaintType.RECIPE, null, false)),
                HttpStatus.CONFLICT);
        verify(complaints, never()).save(any());
    }

    @Test
    void submitRejectsUnknownRecipe() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(recipes.findById(5L)).thenReturn(Optional.empty());

        assertStatus(() -> service.submit("ana", request(ComplaintType.RECIPE, null, false)),
                HttpStatus.NOT_FOUND);
    }

    @Test
    void submitRejectsCommentsForNow() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));

        assertStatus(() -> service.submit("ana", request(ComplaintType.RECIPE_COMMENT, null, false)),
                HttpStatus.BAD_REQUEST);
    }

    // ---------------------------------------------------------------- withdraw

    @Test
    void withdrawChangesStatusOfNewComplaint() {
        Complaint complaint = complaint(ComplaintStatus.NEW);
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(complaints.findByIdAndReporterId(10L, 1L)).thenReturn(Optional.of(complaint));

        ComplaintDto dto = service.withdraw("ana", 10L);

        assertThat(dto.status()).isEqualTo(ComplaintStatus.WITHDRAWN);
        assertThat(dto.statusChangedAt()).isNotNull();
        verifyNoInteractions(notifications);
    }

    @Test
    void withdrawRejectsDecidedComplaint() {
        Complaint complaint = complaint(ComplaintStatus.ACCEPTED);
        when(users.findByUsername("ana")).thenReturn(Optional.of(ana));
        when(complaints.findByIdAndReporterId(10L, 1L)).thenReturn(Optional.of(complaint));

        assertStatus(() -> service.withdraw("ana", 10L), HttpStatus.CONFLICT);
        assertThat(complaint.getStatus()).isEqualTo(ComplaintStatus.ACCEPTED);
    }

    @Test
    void withdrawDoesNotFindSomeoneElsesComplaint() {
        when(users.findByUsername("marko")).thenReturn(Optional.of(marko));
        when(complaints.findByIdAndReporterId(10L, 2L)).thenReturn(Optional.empty());

        assertStatus(() -> service.withdraw("marko", 10L), HttpStatus.NOT_FOUND);
    }

    // ---------------------------------------------------------------- decision

    @Test
    void acceptNotifiesReporter() {
        when(complaints.findById(10L)).thenReturn(Optional.of(complaint(ComplaintStatus.NEW)));

        ComplaintDto dto = service.accept(10L, false);

        assertThat(dto.status()).isEqualTo(ComplaintStatus.ACCEPTED);
        verify(notifications).send(eq(ana), eq(NotificationType.COMPLAINT_DECISION),
                contains("accepted"), eq(10L));
    }

    @Test
    void acceptWithRemovalDeletesTheRecipe() {
        when(complaints.findById(10L)).thenReturn(Optional.of(complaint(ComplaintStatus.NEW)));

        service.accept(10L, true);

        verify(recipeService).deleteAsAdmin(5L);
    }

    @Test
    void rejectNotifiesReporter() {
        when(complaints.findById(10L)).thenReturn(Optional.of(complaint(ComplaintStatus.NEW)));

        ComplaintDto dto = service.reject(10L, " Not justified. ");

        assertThat(dto.decisionReason()).isEqualTo("Not justified.");
        assertThat(dto.status()).isEqualTo(ComplaintStatus.REJECTED);
        verify(notifications).send(eq(ana), eq(NotificationType.COMPLAINT_DECISION),
                contains("Reason: Not justified."), eq(10L));
    }

    @Test
    void rejectRequiresReason() {
        assertStatus(() -> service.reject(10L, "  "), HttpStatus.BAD_REQUEST);
        verifyNoInteractions(complaints, notifications);
    }

    @Test
    void withdrawnComplaintCannotBeDecided() {
        when(complaints.findById(10L)).thenReturn(Optional.of(complaint(ComplaintStatus.WITHDRAWN)));

        assertStatus(() -> service.accept(10L, false), HttpStatus.CONFLICT);
        assertStatus(() -> service.reject(10L, "No"), HttpStatus.CONFLICT);
        verifyNoInteractions(notifications);
    }

    // ----------------------------------------------------------------- helpers

    private static CreateComplaintRequest request(ComplaintType type, String explanation, Boolean image) {
        return new CreateComplaintRequest(type, 5L, ComplaintReason.SPAM, explanation, image);
    }

    private Complaint complaint(ComplaintStatus status) {
        Complaint complaint = new Complaint();
        complaint.setId(10L);
        complaint.setReporter(ana);
        complaint.setType(ComplaintType.RECIPE);
        complaint.setTargetId(5L);
        complaint.setTargetTitle("Apple pie");
        complaint.setReason(ComplaintReason.SPAM);
        complaint.setStatus(status);
        return complaint;
    }

    private static Recipe recipe(User author) {
        Recipe recipe = new Recipe();
        recipe.setId(5L);
        recipe.setTitle("Apple pie");
        recipe.setAuthor(author);
        return recipe;
    }

    private static User user(Long id, String username) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        return user;
    }

    private static void assertStatus(Runnable call, HttpStatus status) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(status));
    }
}
