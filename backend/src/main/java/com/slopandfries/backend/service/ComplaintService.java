package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.ComplaintDto;
import com.slopandfries.backend.dto.CreateComplaintRequest;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.model.Complaint;
import com.slopandfries.backend.model.ComplaintStatus;
import com.slopandfries.backend.model.ComplaintType;
import com.slopandfries.backend.model.ComplaintView;
import com.slopandfries.backend.model.NotificationType;
import com.slopandfries.backend.model.Recipe;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.ComplaintRepository;
import com.slopandfries.backend.repository.RecipeRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ComplaintService {

    public static final int MAX_PAGE_SIZE = 50;

    // names accepted by the admin list -> entity properties
    private static final Map<String, String> SORT_PROPERTIES = Map.of(
            "date", "dateTime",
            "recipe", "targetTitle",
            "reporter", "reporter.username",
            "reason", "reason",
            "status", "status");

    private final ComplaintRepository complaints;
    private final UserRepository users;
    private final RecipeRepository recipes;
    private final NotificationService notifications;
    private final RecipeService recipeService;

    // ------------------------------------------------------------------- user

    @Transactional
    public ComplaintDto submit(String username, CreateComplaintRequest body) {
        User reporter = currentUser(username);
        if (body.type() != ComplaintType.RECIPE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only recipes can be reported for now.");
        }
        Recipe recipe = recipes.findById(body.targetId()).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "This recipe does not exist anymore."));
        if (recipe.getAuthor() != null && Objects.equals(recipe.getAuthor().getId(), reporter.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot report your own recipe.");
        }
        if (complaints.existsByReporterIdAndTypeAndTargetIdAndStatus(
                reporter.getId(), body.type(), recipe.getId(), ComplaintStatus.NEW)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You have already reported this recipe. Wait until an administrator decides.");
        }

        Complaint complaint = new Complaint();
        complaint.setReporter(reporter);
        complaint.setType(body.type());
        complaint.setTargetId(recipe.getId());
        complaint.setTargetTitle(recipe.getTitle());
        complaint.setReason(body.reason());
        complaint.setExplanation(blankToNull(body.explanation()));
        complaint.setImageReported(Boolean.TRUE.equals(body.imageReported()));
        Complaint saved = complaints.save(complaint);

        notifications.sendToAdmins(NotificationType.COMPLAINT_SUBMITTED,
                reporter.getUsername() + " reported the recipe \"" + recipe.getTitle() + "\".",
                saved.getId(), reporter);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<ComplaintDto> mine(String username, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Order.desc("dateTime"), Sort.Order.desc("id")));
        return PageResponse.from(
                complaints.findByReporterId(currentUser(username).getId(), pageable).map(this::toDto));
    }

    @Transactional
    public ComplaintDto withdraw(String username, Long id) {
        Complaint complaint = complaints.findByIdAndReporterId(id, currentUser(username).getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "This report does not exist."));
        changeStatus(complaint, ComplaintStatus.WITHDRAWN);
        return toDto(complaint);
    }

    // ------------------------------------------------------------------ admin

    @Transactional(readOnly = true)
    public PageResponse<ComplaintDto> adminList(ComplaintView view, String search, String sort,
                                                boolean ascending, int page, int size) {
        String property = SORT_PROPERTIES.get(sort);
        if (property == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The reports cannot be sorted by " + sort + ".");
        }
        Sort.Direction direction = ascending ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(new Sort.Order(direction, property), Sort.Order.desc("id")));
        return PageResponse.from(complaints.search(view.statuses(), search == null ? "" : search.trim(), pageable)
                .map(this::toDto));
    }

    @Transactional(readOnly = true)
    public ComplaintDto adminGet(Long id) {
        return toDto(existing(id));
    }

    @Transactional
    public ComplaintDto accept(Long id, boolean removeContent) {
        ComplaintDto accepted = decide(id, ComplaintStatus.ACCEPTED, "accepted", null, removeContent);
        if (!removeContent || accepted.type() != ComplaintType.RECIPE) {
            return accepted;
        }
        // other open reports of the same recipe are settled by removing it
        complaints.findByTypeAndTargetIdAndStatus(accepted.type(), accepted.targetId(), ComplaintStatus.NEW).stream()
                .filter(other -> !other.getId().equals(id))
                .forEach(other -> decide(other.getId(), ComplaintStatus.ACCEPTED, "accepted", null, true));
        recipeService.deleteAsAdmin(accepted.targetId());
        return toDto(existing(id));
    }

    @Transactional
    public ComplaintDto reject(Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter why the report is rejected.");
        }
        return decide(id, ComplaintStatus.REJECTED, "rejected", reason.trim(), false);
    }

    // ---------------------------------------------------------------- helpers

    private ComplaintDto decide(Long id, ComplaintStatus status, String decision,
                                String reason, boolean removed) {
        Complaint complaint = existing(id);
        changeStatus(complaint, status);
        complaint.setDecisionReason(reason);
        String details = reason != null ? " Reason: " + reason : removed ? " The recipe was removed." : "";
        notifications.send(complaint.getReporter(), NotificationType.COMPLAINT_DECISION,
                "Your report of the recipe \"" + complaint.getTargetTitle() + "\" was " + decision + "." + details,
                complaint.getId());
        return toDto(complaint);
    }

    private Complaint existing(Long id) {
        return complaints.findById(id).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Report with id " + id + " does not exist."));
    }

    private static void changeStatus(Complaint complaint, ComplaintStatus status) {
        if (!complaint.isNew()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This report has already been decided or withdrawn. Refresh the page.");
        }
        complaint.setStatus(status);
        complaint.setStatusChangedAt(LocalDateTime.now());
    }

    private ComplaintDto toDto(Complaint c) {
        return new ComplaintDto(
                c.getId(),
                c.getReporter().getUsername(),
                c.getType(),
                c.getTargetId(),
                c.getTargetTitle(),
                c.getType() == ComplaintType.RECIPE && recipes.existsById(c.getTargetId()),
                c.getReason(),
                c.getExplanation(),
                c.isImageReported(),
                c.getStatus(),
                c.getDateTime(),
                c.getStatusChangedAt(),
                c.getDecisionReason());
    }

    private User currentUser(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Your account no longer exists. Please sign in again."));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
