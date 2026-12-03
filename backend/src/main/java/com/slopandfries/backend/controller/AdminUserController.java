package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.AdminUserDto;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.service.UserAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

//   GET  /api/admin/users?search=&page=0&size=10   list users (search by username or e-mail)
//   POST /api/admin/users/{id}/admin-role          give the user the ADMIN role
// The promoted user gets admin access after the next sign-in (the role is stored in the JWT).
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserAdminService userAdmin;

    @GetMapping
    public PageResponse<AdminUserDto> list(@RequestParam(defaultValue = "") String search,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return userAdmin.search(search, page, size);
    }

    @PostMapping("/{id}/admin-role")
    public AdminUserDto assignAdminRole(@PathVariable Long id) {
        return userAdmin.assignAdminRole(id);
    }
}
