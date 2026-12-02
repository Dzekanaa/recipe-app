package com.slopandfries.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "meal_types")
@NoArgsConstructor
public class MealType extends LookupEntity {

    public MealType(String name) {
        super(name);
    }
}
