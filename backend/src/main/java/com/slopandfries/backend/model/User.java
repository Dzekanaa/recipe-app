package com.slopandfries.backend.model;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// One class for every account. Administrators are users with role ADMIN
// (replaces the old Account / User / Administrator hierarchy).
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.USER;

    // activation flag: becomes true after the activation e-mail is confirmed
    @Column(nullable = false)
    private boolean enabled = false;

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

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }
}
