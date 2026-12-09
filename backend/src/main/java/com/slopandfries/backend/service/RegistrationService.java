package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.RegisterRequest;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.UserRepository;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

// Creates a new account and e-mails the activation link.
// The account stays disabled (enabled = false) until the link is confirmed.
@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final ActivationService activationService;

    @Transactional
    public User register(RegisterRequest request) {
        String username = request.username().trim();
        String email = normalizeEmail(request.email());

        if (users.existsByUsernameIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This username is already taken.");
        }
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account with this e-mail is already registered.");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        User saved = users.save(user);
        // if the e-mail cannot be sent this throws and the whole registration is rolled back
        activationService.sendActivationEmail(saved);
        return saved;
    }

    // used by the register form to warn about a taken username while the user is still typing
    @Transactional(readOnly = true)
    public boolean isUsernameAvailable(String username) {
        return !users.existsByUsernameIgnoreCase(username.trim());
    }

    @Transactional(readOnly = true)
    public boolean isEmailAvailable(String email) {
        return !users.existsByEmailIgnoreCase(normalizeEmail(email));
    }

    // e-mails are stored in lower case so "Ana@x.com" and "ana@x.com" are the same account
    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
