package com.slopandfries.backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

//Region of a user. A recipe keeps its own copy (authorRegion), so changing
//the user's region does not change already published recipes.

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class Region {

    private String country;
    private String name;
    private Double latitude;
    private Double longitude;
}
