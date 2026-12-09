package com.slopandfries.backend.service;

import com.slopandfries.backend.dto.ChangePasswordRequest;
import com.slopandfries.backend.dto.ProfileDto;
import com.slopandfries.backend.dto.UpdateProfileRequest;
import com.slopandfries.backend.model.User;
import com.slopandfries.backend.repository.RecipeRepository;
import com.slopandfries.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class ProfileService {

    public static final String PICTURE_URL_PREFIX = "/api/files/profile-pictures/";

    private final UserRepository users;
    private final RecipeRepository recipes;
    private final ProfilePictureStorage pictures;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public ProfileDto getOwn(String username) {
        return toDto(currentUser(username), true);
    }

    // other users can only see activated accounts
    @Transactional(readOnly = true)
    public ProfileDto getPublic(String username) {
        User user = users.findByUsername(username)
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User \"" + username + "\" does not exist."));
        return toDto(user, false);
    }

    @Transactional
    public ProfileDto update(String username, UpdateProfileRequest request) {
        User user = currentUser(username);
        user.setBio(blankToNull(request.bio()));

        String code = blankToNull(request.regionCode());
        if (code == null) {
            user.setRegion(null);
        } else {
            user.setRegion(RegionCatalog.byCode(code)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "Unknown region. Choose one from the list."))
                    .toRegion());
        }
        return toDto(user, true);
    }

    // 400 (not 401) for a wrong current password: the user is signed in, only the form input is wrong,
    // and a 401 would look like an expired session to the frontend.
    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        User user = currentUser(username);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The current password is incorrect.");
        }
        if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The new password must be different from the current one.");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional
    public ProfileDto uploadPicture(String username, MultipartFile file) {
        User user = currentUser(username);
        String oldName = user.getProfilePicture();
        String newName = pictures.store(file);
        user.setProfilePicture(newName);
        // keep disk and database in sync: drop the old file only if the change is saved,
        // drop the new one if it is not
        afterTransaction(() -> pictures.delete(oldName), () -> pictures.delete(newName));
        return toDto(user, true);
    }

    @Transactional
    public ProfileDto deletePicture(String username) {
        User user = currentUser(username);
        String oldName = user.getProfilePicture();
        user.setProfilePicture(null);
        afterTransaction(() -> pictures.delete(oldName), () -> { });
        return toDto(user, true);
    }

    // ---------------------------------------------------------------- helpers

    private User currentUser(String username) {
        // the token is valid but the user is gone (e.g. database was reset)
        return users.findByUsername(username).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, "Your account no longer exists. Please sign in again."));
    }

    private ProfileDto toDto(User user, boolean own) {
        String picture = user.getProfilePicture() == null ? null : PICTURE_URL_PREFIX + user.getProfilePicture();
        return new ProfileDto(
                user.getId(),
                user.getUsername(),
                own ? user.getEmail() : null,
                user.getBio(),
                RegionCatalog.toDto(user.getRegion()),
                picture,
                recipes.countByAuthorId(user.getId()),
                user.getRole(),
                own);
    }

    private static void afterTransaction(Runnable onCommit, Runnable onRollback) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            onCommit.run(); // no transaction (e.g. unit test)
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) onCommit.run();
                else onRollback.run();
            }
        });
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
