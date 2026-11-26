package com.slopandfries.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Derived values (average rating, number of ratings, allergens, number of steps)
// are intentionally NOT stored. They are computed from ratings, ingredients and steps.
@Entity
@Table(name = "recipes")
@Getter
@Setter
@NoArgsConstructor
public class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @ManyToOne(optional = false)
    @JoinColumn(name = "course_type_id")
    private CourseType courseType;

    @ManyToOne(optional = false)
    @JoinColumn(name = "meal_type_id")
    private MealType mealType;

    @ManyToOne(optional = false)
    @JoinColumn(name = "diet_type_id")
    private DietType dietType;

    @Column(nullable = false)
    private Integer servings;

    // total preparation time in minutes
    @Column(nullable = false)
    private Integer totalTime;

    // optional, kcal per serving (extra, not in the specification)
    private Integer calories;

    private String videoUrl;

    // "recipe story"
    @Column(columnDefinition = "TEXT")
    private String story;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // explanation of the changes, only for modified recipes
    @Column(columnDefinition = "TEXT")
    private String modificationNote;

    // origin of the recipe (optional)
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "country", column = @Column(name = "origin_country")),
            @AttributeOverride(name = "region", column = @Column(name = "origin_region")),
            @AttributeOverride(name = "city", column = @Column(name = "origin_city")),
            @AttributeOverride(name = "latitude", column = @Column(name = "origin_latitude")),
            @AttributeOverride(name = "longitude", column = @Column(name = "origin_longitude"))
    })
    private Cuisine origin;

    // copy of the author's region at the time of publishing
    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "country", column = @Column(name = "author_region_country")),
            @AttributeOverride(name = "name", column = @Column(name = "author_region_name")),
            @AttributeOverride(name = "latitude", column = @Column(name = "author_region_latitude")),
            @AttributeOverride(name = "longitude", column = @Column(name = "author_region_longitude"))
    })
    private Region authorRegion;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false)
    @JoinColumn(name = "main_photo_id")
    private Photo mainPhoto;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "recipe_id")
    private List<Photo> additionalPhotos = new ArrayList<>();

    // optional: the recipe stays if the author is deleted
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "author_id")
    private User author;

    // the recipe this one is a modification of (null for originals)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_recipe_id")
    private Recipe originalRecipe;

    @OneToMany(mappedBy = "originalRecipe")
    private List<Recipe> modifications = new ArrayList<>();

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stepNumber ASC")
    private List<Step> steps = new ArrayList<>();

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RecipeIngredient> ingredients = new ArrayList<>();
}
