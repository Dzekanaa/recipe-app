package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.Role;

// email is filled only on your own profile (null for other users).
// profilePictureUrl is a path on the backend, e.g. /api/files/profile-pictures/<id>.jpg
public record ProfileDto(
        Long id,
        String username,
        String email,
        String bio,
        RegionDto region,
        String profilePictureUrl,
        long publishedRecipes,
        Role role,
        boolean own) {
}
