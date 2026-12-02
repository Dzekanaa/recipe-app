package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.AdminUserDto;
import com.slopandfries.backend.dto.PageResponse;
import com.slopandfries.backend.model.Role;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    public static final int MAX_PAGE_SIZE = 100;

    private final UserRepository users;

    @Transactional(readOnly = true)
    public PageResponse<AdminUserDto> search(String search, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, MAX_PAGE_SIZE),
                Sort.by(Sort.Order.asc("username").ignoreCase()));
        String term = search == null ? "" : search.trim();
        Page<User> result = term.isEmpty()
                ? users.findAll(pageable)
                : users.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(term, term, pageable);
        return PageResponse.from(result.map(AdminUserDto::from));
    }

    @Transactional
    public AdminUserDto assignAdminRole(Long id) {
        User user = users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "User with id " + id + " does not exist."));
        if (user.isAdmin()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "User \"" + user.getUsername() + "\" is already an administrator.");
        }
        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "User \"" + user.getUsername() + "\" has not activated their account yet. "
                            + "Only activated users can become administrators.");
        }
        user.setRole(Role.ADMIN);
        return AdminUserDto.from(user);
    }
}
