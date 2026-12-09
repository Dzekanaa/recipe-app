package com.slopandfries.backend.dto;

// Body of POST /api/admin/category-requests/{id}/reject
// alternativeCategoryId: an existing category to put the ingredient in instead, or null for a plain rejection.
public record RejectCategoryRequest(Long alternativeCategoryId) {
}
