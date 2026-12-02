package com.slopandfries.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "ingredient_categories")
@NoArgsConstructor
public class IngredientCategory extends LookupEntity {

    public IngredientCategory(String name) {
        super(name);
    }
}
