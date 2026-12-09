package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.IngredientOptionDto;
import com.slopandfries.backend.repository.IngredientRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class IngredientService {

    private final IngredientRepository ingredients;

    @Transactional(readOnly = true)
    public List<IngredientOptionDto> findAll() {
        return ingredients.findAll(Sort.by(Sort.Order.asc("name").ignoreCase())).stream()
                .map(i -> new IngredientOptionDto(i.getId(), i.getName(), i.getCategory().getName()))
                .toList();
    }
}
