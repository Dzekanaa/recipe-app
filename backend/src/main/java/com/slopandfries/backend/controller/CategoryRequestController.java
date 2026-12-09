package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.CategoryRequestDto;
import com.slopandfries.backend.dto.CreateCategoryRequest;
import com.slopandfries.backend.service.IngredientCategoryRequestService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

//   POST /api/users/me/category-requests   ask for a new ingredient category (signed in)
@RestController
@RequestMapping("/api/users/me/category-requests")
@RequiredArgsConstructor
public class CategoryRequestController {

    private final IngredientCategoryRequestService requests;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryRequestDto submit(Authentication auth, @Valid @RequestBody CreateCategoryRequest request) {
        return requests.submit(auth.getName(), request);
    }
}
