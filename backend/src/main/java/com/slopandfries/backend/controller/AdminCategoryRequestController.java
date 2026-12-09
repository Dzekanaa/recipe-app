package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.CategoryRequestDto;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.dto.RejectCategoryRequest;
import com.slopandfries.backend.service.IngredientCategoryRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

//   GET  /api/admin/category-requests?status=PENDING&page=0&size=10   (status empty = all)
//   POST /api/admin/category-requests/{id}/accept
//   POST /api/admin/category-requests/{id}/reject   { "alternativeCategoryId": 3 | null }
// Only PENDING requests can be accepted or rejected (409 otherwise).
@RestController
@RequestMapping("/api/admin/category-requests")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminCategoryRequestController {

    private final IngredientCategoryRequestService requests;

    @GetMapping
    public PageResponse<CategoryRequestDto> list(@RequestParam(defaultValue = "") String status,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size) {
        return requests.search(status, page, size);
    }

    @PostMapping("/{id}/accept")
    public CategoryRequestDto accept(@PathVariable Long id) {
        return requests.accept(id);
    }

    @PostMapping("/{id}/reject")
    public CategoryRequestDto reject(@PathVariable Long id,
                                     @RequestBody(required = false) RejectCategoryRequest body) {
        return requests.reject(id, body);
    }
}
