package com.slopandfries.backend.dto;

public record RecipeSummaryDto(Long id, String title, String mainPhoto, Integer time, Integer servings, Integer calories, Double averageRating) {}
