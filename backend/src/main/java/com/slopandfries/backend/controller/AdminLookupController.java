package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.AdminLookupDto;
import com.slopandfries.backend.dto.LookupRequest;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.service.lookup.LookupServices;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

// Admin CRUD for every lookup type:
//   GET    /api/admin/lookups/{type}?search=&page=0&size=10&sort=name&dir=asc
//   POST   /api/admin/lookups/{type}          { "name": "..." }
//   PUT    /api/admin/lookups/{type}/{id}     { "name": "..." }
//   DELETE /api/admin/lookups/{type}/{id}     409 + message when in use
// {type} = course-types | meal-types | diet-types | ingredient-categories | allergens
@RestController
@RequestMapping("/api/admin/lookups/{type}")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminLookupController {

    private final LookupServices lookups;

    @GetMapping
    public PageResponse<AdminLookupDto> list(@PathVariable String type,
                                             @RequestParam(defaultValue = "") String search,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size,
                                             @RequestParam(defaultValue = "name") String sort,
                                             @RequestParam(defaultValue = "asc") String dir) {
        return lookups.get(type).search(search, page, size, sort, dir);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminLookupDto create(@PathVariable String type, @Valid @RequestBody LookupRequest request) {
        return lookups.get(type).create(request.name());
    }

    @PutMapping("/{id}")
    public AdminLookupDto update(@PathVariable String type, @PathVariable Long id,
                                 @Valid @RequestBody LookupRequest request) {
        return lookups.get(type).update(id, request.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String type, @PathVariable Long id) {
        lookups.get(type).delete(id);
    }
}
