package com.slopandfries.backend.config;

import com.slopandfries.backend.model.Administrator;
import com.slopandfries.backend.repository.AccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

// Creates the first administrator account if it does not exist yet.
// Credentials come from application.properties (app.admin.*).
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class AdminSeeder implements ApplicationRunner {

    private final AccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String email;
    private final String password;

    public AdminSeeder(AccountRepository accounts, PasswordEncoder passwordEncoder,
                       @Value("${app.admin.username:admin}") String username,
                       @Value("${app.admin.email:admin@slopandfries.com}") String email,
                       @Value("${app.admin.password:admin123}") String password) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (accounts.existsByUsername(username)) return;

        Administrator admin = new Administrator();
        admin.setUsername(username);
        admin.setEmail(email);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setEnabled(true);
        accounts.save(admin);
    }
}
