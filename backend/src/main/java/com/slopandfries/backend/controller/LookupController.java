package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.LookupDto;
import com.slopandfries.backend.dto.LookupsResponse;
import com.slopandfries.backend.service.lookup.LookupServices;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Public, read-only: used by recipe forms and filters.
@RestController
@RequestMapping("/api/lookups")
@RequiredArgsConstructor
public class LookupController {

    private final LookupServices lookups;

    @GetMapping
    public LookupsResponse all() {
        return new LookupsResponse(
                lookups.get("course-types").findAll(),
                lookups.get("meal-types").findAll(),
                lookups.get("diet-types").findAll(),
                lookups.get("ingredient-categories").findAll(),
                lookups.get("allergens").findAll());
    }

    @GetMapping("/{type}")
    public List<LookupDto> byType(@PathVariable String type) {
        return lookups.get(type).findAll();
    }
}
