package com.slopandfries.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// A user asks for a new ingredient category that would describe an existing ingredient better.
// Accepted: the category is created (or reused if it exists by then) and the ingredient is moved to it.
// Rejected: optionally with an existing category the admin moved the ingredient to instead.
@Entity
@Table(name = "ingredient_category_requests")
@Getter
@Setter
@NoArgsConstructor
public class IngredientCategoryRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id")
    private User author;

    @ManyToOne(optional = false)
    @JoinColumn(name = "ingredient_id")
    private Ingredient ingredient;

    @Column(nullable = false, length = 100)
    private String suggestedCategoryName;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RequestStatus status = RequestStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // when the admin accepted or rejected it
    private LocalDateTime decidedAt;

    // set only for ALTERNATIVE_PROPOSED
    @ManyToOne
    @JoinColumn(name = "proposed_category_id")
    private IngredientCategory proposedCategory;

    public boolean isPending() {
        return status == RequestStatus.PENDING;
    }
}
