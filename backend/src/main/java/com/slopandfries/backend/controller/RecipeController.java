package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.CreateRecipeRequest;
import com.slopandfries.backend.dto.RecipeDetailsDto;
import com.slopandfries.backend.service.RecipeService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

//   POST /api/recipes        create a recipe (signed in), 201 Created; multipart/form-data:
//                              "recipe"    JSON (CreateRecipeRequest), sent with Content-Type application/json
//                              "mainPhoto" image, required (checked in RecipeService for a readable message)
//                              "photos"    images, optional, repeated (max 10)
//                              "video"     MP4/WebM, optional
//   GET  /api/recipes/{id}   the full recipe (public)
@RestController
@RequestMapping("/api/recipes")
@RequiredArgsConstructor
public class RecipeController {

    private final RecipeService recipes;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public RecipeDetailsDto create(Authentication auth,
                                   @Valid @RequestPart("recipe") CreateRecipeRequest request,
                                   @RequestPart(name = "mainPhoto", required = false) MultipartFile mainPhoto,
                                   @RequestPart(name = "photos", required = false) List<MultipartFile> photos,
                                   @RequestPart(name = "video", required = false) MultipartFile video) {
        return recipes.create(auth.getName(), request, mainPhoto, photos, video);
    }

    // digits only, so /api/recipes/newest or /popular never end up here
    @GetMapping("/{id:\\d+}")
    public RecipeDetailsDto byId(@PathVariable Long id) {
        return recipes.get(id);
    }
}
