package com.slopandfries.backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "course_types")
@NoArgsConstructor
public class CourseType extends LookupEntity {

    public CourseType(String name) {
        super(name);
    }
}
