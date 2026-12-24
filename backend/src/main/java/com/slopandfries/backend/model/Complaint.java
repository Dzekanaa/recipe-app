package com.slopandfries.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// A user's report of inappropriate content ("report" in the user interface).
@Entity
@Table(name = "complaints")
@Getter
@Setter
@NoArgsConstructor
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id")
    private User reporter;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ComplaintType type;

    // id of the reported Recipe or RecipeComment, depending on type
    @Column(nullable = false)
    private Long targetId;

    // copy of the recipe title, so the complaint stays readable after the recipe is deleted
    @Column(nullable = false)
    private String targetTitle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ComplaintReason reason;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    // the reporter also marked the content's image as inappropriate
    @Column(nullable = false)
    private boolean imageReported = false;

    @Column(nullable = false)
    private LocalDateTime dateTime = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ComplaintStatus status = ComplaintStatus.NEW;

    // when it was accepted, rejected or withdrawn
    private LocalDateTime statusChangedAt;

    // why an administrator rejected the report, null otherwise
    @Column(columnDefinition = "TEXT")
    private String decisionReason;

    public boolean isNew() {
        return status == ComplaintStatus.NEW;
    }
}
