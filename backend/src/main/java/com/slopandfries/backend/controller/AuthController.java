package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.LoginRequest;
import com.slopandfries.backend.dto.LoginResponse;
import com.slopandfries.backend.model.Account;
import com.slopandfries.backend.model.Administrator;
import com.slopandfries.backend.repository.AccountRepository;
import com.slopandfries.backend.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Minimal login that issues the JWT the frontend expects (claim "role" = ADMIN | USER).
// If someone else on the team builds the full auth feature, keep JwtService and replace this.
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        Account account = accounts.findByUsernameOrEmail(request.username(), request.username())
                .filter(a -> passwordEncoder.matches(request.password(), a.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Wrong username or password."));
        if (!account.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your account is not activated yet. Check your e-mail.");
        }
        String role = account instanceof Administrator ? "ADMIN" : "USER";
        return new LoginResponse(jwtService.generateToken(account.getUsername(), role), account.getUsername(), role);
    }
}
