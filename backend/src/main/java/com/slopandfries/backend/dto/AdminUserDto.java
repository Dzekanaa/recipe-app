package com.slopandfries.backend.dto;

import com.slopandfries.backend.model.Role;
import com.slopandfries.backend.model.User;

// Row in the admin "Users" table. Never contains the password.
public record AdminUserDto(Long id, String username, String email, Role role, boolean enabled) {

    public static AdminUserDto from(User user) {
        return new AdminUserDto(user.getId(), user.getUsername(), user.getEmail(), user.getRole(), user.isEnabled());
    }
}
