package com.slopandfries.backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Common base for simple "lookup" tables that the admin manages
// (course types, meal types, diet types, ingredient categories, allergens).
// Every subclass keeps its own table, this class only shares the id and name columns.
@MappedSuperclass
@Getter
@Setter
@NoArgsConstructor
public abstract class LookupEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    protected LookupEntity(String name) {
        this.name = name;
    }
}
