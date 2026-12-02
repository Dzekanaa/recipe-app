package com.slopandfries.backend.dto;

import java.util.List;

// All lookup values in one response, so the frontend loads them with a single request.
public record LookupsResponse(
        List<LookupDto> courseTypes,
        List<LookupDto> mealTypes,
        List<LookupDto> dietTypes,
        List<LookupDto> ingredientCategories,
        List<LookupDto> allergens) {
}
