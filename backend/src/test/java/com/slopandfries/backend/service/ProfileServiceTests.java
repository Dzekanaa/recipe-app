package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.slopandfries.backend.dto.ChangePasswordRequest;
import com.slopandfries.backend.dto.ProfileDto;
import com.slopandfries.backend.dto.UpdateProfileRequest;
import com.slopandfries.backend.model.Role;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.RecipeRepository;
import com.slopandfries.backend.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTests {

    @Mock
    private UserRepository users;
    @Mock
    private RecipeRepository recipes;
    @Mock
    private ProfilePictureStorage pictures;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private ProfileService service;

    @Test
    void ownProfileContainsEmailAndCalculatedRecipeCount() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user("ana", true)));
        when(recipes.countByAuthorId(1L)).thenReturn(3L);

        ProfileDto profile = service.getOwn("ana");

        assertThat(profile.email()).isEqualTo("ana@example.com");
        assertThat(profile.publishedRecipes()).isEqualTo(3);
        assertThat(profile.own()).isTrue();
    }

    @Test
    void publicProfileHidesEmail() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user("ana", true)));

        ProfileDto profile = service.getPublic("ana");

        assertThat(profile.email()).isNull();
        assertThat(profile.own()).isFalse();
    }

    @Test
    void publicProfileOfNotActivatedUserIsNotFound() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user("ana", false)));

        assertStatus(() -> service.getPublic("ana"), HttpStatus.NOT_FOUND);
    }

    @Test
    void updateSetsBioAndRegionFromCatalog() {
        User user = user("ana", true);
        when(users.findByUsername("ana")).thenReturn(Optional.of(user));

        ProfileDto profile = service.update("ana", new UpdateProfileRequest("  I love soups.  ", "RS-VO"));

        assertThat(user.getBio()).isEqualTo("I love soups.");
        assertThat(user.getRegion().getName()).isEqualTo("Vojvodina");
        assertThat(profile.region().code()).isEqualTo("RS-VO");
    }

    @Test
    void updateWithEmptyRegionClearsIt() {
        User user = user("ana", true);
        user.setRegion(RegionCatalog.byCode("RS-BG").orElseThrow().toRegion());
        when(users.findByUsername("ana")).thenReturn(Optional.of(user));

        service.update("ana", new UpdateProfileRequest(null, ""));

        assertThat(user.getRegion()).isNull();
    }

    @Test
    void updateRejectsUnknownRegion() {
        when(users.findByUsername("ana")).thenReturn(Optional.of(user("ana", true)));

        assertStatus(() -> service.update("ana", new UpdateProfileRequest(null, "XX")), HttpStatus.BAD_REQUEST);
    }

    @Test
    void uploadReplacesPictureAndDeletesOldFile() {
        User user = user("ana", true);
        user.setProfilePicture("old.jpg");
        MockMultipartFile file = new MockMultipartFile("file", "me.png", "image/png", new byte[] {1});
        when(users.findByUsername("ana")).thenReturn(Optional.of(user));
        when(pictures.store(file)).thenReturn("new.png");

        ProfileDto profile = service.uploadPicture("ana", file);

        assertThat(user.getProfilePicture()).isEqualTo("new.png");
        assertThat(profile.profilePictureUrl()).isEqualTo("/api/files/profile-pictures/new.png");
        verify(pictures).delete("old.jpg");
    }

    // ---------------------------------------------------------- change password

    @Test
    void changePasswordStoresEncodedNewPassword() {
        User user = user("ana", true);
        user.setPassword("old-hash");
        when(users.findByUsername("ana")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass1", "old-hash")).thenReturn(true);
        when(passwordEncoder.matches("newPass12", "old-hash")).thenReturn(false);
        when(passwordEncoder.encode("newPass12")).thenReturn("new-hash");

        service.changePassword("ana", new ChangePasswordRequest("oldPass1", "newPass12"));

        assertThat(user.getPassword()).isEqualTo("new-hash");
    }

    @Test
    void changePasswordRejectsWrongCurrentPassword() {
        User user = user("ana", true);
        user.setPassword("old-hash");
        when(users.findByUsername("ana")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

        assertStatus(() -> service.changePassword("ana", new ChangePasswordRequest("wrong", "newPass12")),
                HttpStatus.BAD_REQUEST);
        assertThat(user.getPassword()).isEqualTo("old-hash");
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void changePasswordRejectsSamePassword() {
        User user = user("ana", true);
        user.setPassword("old-hash");
        when(users.findByUsername("ana")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("oldPass1", "old-hash")).thenReturn(true);

        assertStatus(() -> service.changePassword("ana", new ChangePasswordRequest("oldPass1", "oldPass1")),
                HttpStatus.BAD_REQUEST);
        verify(passwordEncoder, never()).encode(anyString());
    }

    private static void assertStatus(Runnable call, HttpStatus status) {
        assertThatThrownBy(call::run)
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode()).isEqualTo(status));
    }

    private static User user(String username, boolean enabled) {
        User user = new User();
        user.setId(1L);
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setPassword("x");
        user.setRole(Role.USER);
        user.setEnabled(enabled);
        return user;
    }
}
