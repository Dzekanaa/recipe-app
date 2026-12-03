package com.slopandfries.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "allergens")
@NoArgsConstructor
public class Allergen extends LookupEntity {

    public Allergen(String name) {
        super(name);
    }
}
