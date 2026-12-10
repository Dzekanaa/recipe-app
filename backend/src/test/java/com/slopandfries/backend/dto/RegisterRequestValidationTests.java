package com.slopandfries.backend.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RegisterRequestValidationTests {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void acceptsValidRequest() {
        assertThat(violations("zoki_1", "zoki@example.com", "Secret123")).isEmpty();
    }

    @Test
    void rejectsInvalidUsername() {
        assertThat(violations("ab", "zoki@example.com", "Secret123")).isNotEmpty();
        assertThat(violations("zoki zoki", "zoki@example.com", "Secret123")).isNotEmpty();
    }

    @Test
    void rejectsInvalidEmail() {
        assertThat(violations("zoki", "zoki@example", "Secret123")).isNotEmpty();
        assertThat(violations("zoki", "zoki.example.com", "Secret123")).isNotEmpty();
    }

    @Test
    void rejectsWeakPassword() {
        assertThat(violations("zoki", "zoki@example.com", "short1A")).isNotEmpty();
        assertThat(violations("zoki", "zoki@example.com", "secret123")).isNotEmpty();
        assertThat(violations("zoki", "zoki@example.com", "SECRET123")).isNotEmpty();
        assertThat(violations("zoki", "zoki@example.com", "SecretSecret")).isNotEmpty();
    }

    @Test
    void rejectsPasswordLongerThanBcryptLimit() {
        assertThat(violations("zoki", "zoki@example.com", "Aa1" + "x".repeat(70))).isNotEmpty();
    }

    private static Set<?> violations(String username, String email, String password) {
        return validator.validate(new RegisterRequest(username, email, password));
    }
}
