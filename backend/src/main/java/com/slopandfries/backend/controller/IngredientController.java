package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.IngredientDetailsDto;
import com.slopandfries.backend.dto.IngredientOptionDto;
import com.slopandfries.backend.service.IngredientService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

//   GET /api/ingredients           all ingredients with their category (public, read-only)
//   GET /api/ingredients/details   + default unit and allergens, for the recipe form (public, read-only)
@RestController
@RequestMapping("/api/ingredients")
@RequiredArgsConstructor
public class IngredientController {

    private final IngredientService ingredients;

    @GetMapping
    public List<IngredientOptionDto> all() {
        return ingredients.findAll();
    }

    @GetMapping("/details")
    public List<IngredientDetailsDto> allWithDetails() {
        return ingredients.findAllWithDetails();
    }
}
