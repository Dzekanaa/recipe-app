package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import com.slopandfries.backend.dto.AdminUserDto;
import com.slopandfries.backend.model.Role;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTests {

    @Mock
    private UserRepository users;

    @InjectMocks
    private UserAdminService service;

    @Test
    void assignsAdminRoleToActivatedUser() {
        User user = user(1L, "ana", Role.USER, true);
        when(users.findById(1L)).thenReturn(Optional.of(user));

        AdminUserDto result = service.assignAdminRole(1L);

        assertThat(user.getRole()).isEqualTo(Role.ADMIN);
        assertThat(result.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void rejectsUserWhoIsAlreadyAdmin() {
        when(users.findById(1L)).thenReturn(Optional.of(user(1L, "admin", Role.ADMIN, true)));

        assertStatus(() -> service.assignAdminRole(1L), HttpStatus.CONFLICT);
    }

    @Test
    void rejectsUserWhoHasNotActivatedAccount() {
        User user = user(2L, "marko", Role.USER, false);
        when(users.findById(2L)).thenReturn(Optional.of(user));

        assertStatus(() -> service.assignAdminRole(2L), HttpStatus.CONFLICT);
        assertThat(user.getRole()).isEqualTo(Role.USER);
    }

    @Test
    void rejectsUnknownUser() {
        when(users.findById(99L)).thenReturn(Optional.empty());

        assertStatus(() -> service.assignAdminRole(99L), HttpStatus.NOT_FOUND);
    }

    private static void assertStatus(Runnable call, HttpStatus status) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(status));
    }

    private static User user(Long id, String username, Role role, boolean enabled) {
        User user = new User();
        user.setId(id);
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("x");
        user.setRole(role);
        user.setEnabled(enabled);
        return user;
    }
}
