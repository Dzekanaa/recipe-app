package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.ComplaintDto;
import com.slopandfries.backend.dto.CreateComplaintRequest;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.service.ComplaintService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

// Own reports of inappropriate content (signed in, protected by the /api/users/me/** rule in SecurityConfig):
//   POST /api/users/me/complaints                  report a recipe, 201 Created
//   GET  /api/users/me/complaints?page=0&size=10   newest first
//   POST /api/users/me/complaints/{id}/withdraw    only while the status is NEW (409 otherwise)
@RestController
@RequestMapping("/api/users/me/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaints;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ComplaintDto submit(Authentication auth, @Valid @RequestBody CreateComplaintRequest request) {
        return complaints.submit(auth.getName(), request);
    }

    @GetMapping
    public PageResponse<ComplaintDto> mine(Authentication auth,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return complaints.mine(auth.getName(), page, size);
    }

    @PostMapping("/{id}/withdraw")
    public ComplaintDto withdraw(Authentication auth, @PathVariable Long id) {
        return complaints.withdraw(auth.getName(), id);
    }
}
