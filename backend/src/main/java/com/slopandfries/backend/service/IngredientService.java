package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.IngredientDetailsDto;
import com.slopandfries.backend.dto.IngredientOptionDto;
import com.slopandfries.backend.model.Allergen;
import com.slopandfries.backend.repository.IngredientRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IngredientService {

    private static final Sort BY_NAME = Sort.by(Sort.Order.asc("name").ignoreCase());

    private final IngredientRepository ingredients;

    @Transactional(readOnly = true)
    public List<IngredientOptionDto> findAll() {
        return ingredients.findAll(BY_NAME).stream()
                .map(i -> new IngredientOptionDto(i.getId(), i.getName(), i.getCategory().getName()))
                .toList();
    }

    // for the recipe form: default unit and allergens of every ingredient
    @Transactional(readOnly = true)
    public List<IngredientDetailsDto> findAllWithDetails() {
        return ingredients.findAll(BY_NAME).stream()
                .map(i -> new IngredientDetailsDto(
                        i.getId(),
                        i.getName(),
                        i.getCategory().getName(),
                        i.getUnit(),
                        i.getAllergens().stream()
                                .map(Allergen::getName)
                                .sorted(String.CASE_INSENSITIVE_ORDER)
                                .toList()))
                .toList();
    }
}
