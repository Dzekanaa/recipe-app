package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.ActivateRequest;
import com.slopandfries.backend.dto.AvailabilityResponse;
import com.slopandfries.backend.dto.LoginRequest;
import com.slopandfries.backend.dto.LoginResponse;
import com.slopandfries.backend.dto.RegisterRequest;
import com.slopandfries.backend.dto.RegisterResponse;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.UserRepository;
import com.slopandfries.backend.security.JwtService;
import com.slopandfries.backend.service.ActivationService;
import com.slopandfries.backend.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Login (issues the JWT with the "role" claim, ADMIN | USER), registration and activation.
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RegistrationService registrationService;
    private final ActivationService activationService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        User user = users.findByUsernameOrEmail(request.username(), request.username())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Wrong username or password."));
        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Your account is not activated yet. Check your e-mail.");
        }
        String role = user.getRole().name();
        return new LoginResponse(jwtService.generateToken(user.getUsername(), role), user.getUsername(), role);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        User user = registrationService.register(request);
        return new RegisterResponse(user.getUsername(), user.getEmail());
    }

    // Confirms the link from the activation e-mail. POST (not GET) on purpose: mail scanners
    // open links automatically and must not be able to activate an account by doing so.
    // The answer is a login response, so the user is signed in right after activation.
    @PostMapping("/activate")
    public LoginResponse activate(@Valid @RequestBody ActivateRequest request) {
        User user = activationService.activate(request.token());
        String role = user.getRole().name();
        return new LoginResponse(jwtService.generateToken(user.getUsername(), role), user.getUsername(), role);
    }

    // GET /api/auth/username-available?username=zoki -> { "available": true }
    @GetMapping("/username-available")
    public AvailabilityResponse usernameAvailable(@RequestParam String username) {
        return new AvailabilityResponse(registrationService.isUsernameAvailable(username));
    }

    // GET /api/auth/email-available?email=zoki@example.com -> { "available": false }
    @GetMapping("/email-available")
    public AvailabilityResponse emailAvailable(@RequestParam String email) {
        return new AvailabilityResponse(registrationService.isEmailAvailable(email));
    }
}
