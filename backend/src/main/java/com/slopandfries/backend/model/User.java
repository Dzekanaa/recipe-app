package com.slopandfries.backend.model;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User extends Account {

    private String profilePicture;

    @Embedded
    @AttributeOverrides({
            @AttributeOverride(name = "country", column = @Column(name = "region_country")),
            @AttributeOverride(name = "name", column = @Column(name = "region_name")),
            @AttributeOverride(name = "latitude", column = @Column(name = "region_latitude")),
            @AttributeOverride(name = "longitude", column = @Column(name = "region_longitude"))
    })
    private Region region;

    @Column(columnDefinition = "TEXT")
    private String bio;

    private int numberOfRecipes = 0;

    @ManyToMany
    @JoinTable(
            name = "user_favorite_recipes",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "recipe_id"))
    private Set<Recipe> favoriteRecipes = new HashSet<>();

    // allergens the user is allergic to
    @ManyToMany
    @JoinTable(
            name = "user_allergies",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "allergen_id"))
    private Set<Allergen> allergies = new HashSet<>();
}
