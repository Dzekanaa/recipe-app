package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.slopandfries.backend.dto.RegisterRequest;
import com.slopandfries.backend.model.Role;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTests {

    @Mock
    private UserRepository users;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ActivationService activationService;

    @InjectMocks
    private RegistrationService service;

    @Test
    void createsDisabledUserWithEncodedPasswordAndLowerCaseEmail() {
        when(users.existsByUsernameIgnoreCase("zoki")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("zoki@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hash");
        when(users.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User user = service.register(new RegisterRequest("zoki", "Zoki@Example.com", "Secret123"));

        assertThat(user.getUsername()).isEqualTo("zoki");
        assertThat(user.getEmail()).isEqualTo("zoki@example.com");
        assertThat(user.getPassword()).isEqualTo("hash");
        assertThat(user.getRole()).isEqualTo(Role.USER);
        assertThat(user.isEnabled()).isFalse();
        verify(activationService).sendActivationEmail(user);
    }

    @Test
    void rejectsTakenUsername() {
        when(users.existsByUsernameIgnoreCase("zoki")).thenReturn(true);

        assertConflict(new RegisterRequest("zoki", "zoki@example.com", "Secret123"));
        verify(users, never()).save(any());
        verifyNoInteractions(activationService);
    }

    @Test
    void rejectsEmailThatIsAlreadyRegistered() {
        when(users.existsByUsernameIgnoreCase("zoki")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("zoki@example.com")).thenReturn(true);

        assertConflict(new RegisterRequest("zoki", "ZOKI@example.com", "Secret123"));
        verify(users, never()).save(any());
        verifyNoInteractions(activationService);
    }

    @Test
    void reportsAvailability() {
        when(users.existsByUsernameIgnoreCase("taken")).thenReturn(true);
        when(users.existsByUsernameIgnoreCase("free")).thenReturn(false);
        when(users.existsByEmailIgnoreCase("taken@example.com")).thenReturn(true);

        assertThat(service.isUsernameAvailable(" taken ")).isFalse();
        assertThat(service.isUsernameAvailable("free")).isTrue();
        assertThat(service.isEmailAvailable("Taken@Example.com")).isFalse();
    }

    private void assertConflict(RegisterRequest request) {
        assertThatThrownBy(() -> service.register(request))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }
}
