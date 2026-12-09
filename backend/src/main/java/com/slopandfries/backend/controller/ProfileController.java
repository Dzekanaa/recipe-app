package com.slopandfries.backend.controller;

import com.slopandfries.backend.dto.ChangePasswordRequest;
import com.slopandfries.backend.dto.ProfileDto;
import com.slopandfries.backend.dto.UpdateProfileRequest;
import com.slopandfries.backend.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

//   GET    /api/users/me              own profile             (signed in)
//   PUT    /api/users/me              update bio and region   (signed in)
//   PUT    /api/users/me/password     change password, 204 No Content (signed in)
//   POST   /api/users/me/picture      upload picture, multipart field "file" (signed in)
//   DELETE /api/users/me/picture      remove picture          (signed in)
//   GET    /api/users/{username}      someone's public profile
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profiles;

    @GetMapping("/me")
    public ProfileDto me(Authentication auth) {
        return profiles.getOwn(auth.getName());
    }

    @PutMapping("/me")
    public ProfileDto update(Authentication auth, @Valid @RequestBody UpdateProfileRequest request) {
        return profiles.update(auth.getName(), request);
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(Authentication auth, @Valid @RequestBody ChangePasswordRequest request) {
        profiles.changePassword(auth.getName(), request);
    }

    @PostMapping(path = "/me/picture", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProfileDto uploadPicture(Authentication auth, @RequestParam("file") MultipartFile file) {
        return profiles.uploadPicture(auth.getName(), file);
    }

    @DeleteMapping("/me/picture")
    public ProfileDto deletePicture(Authentication auth) {
        return profiles.deletePicture(auth.getName());
    }

    @GetMapping("/{username}")
    public ProfileDto byUsername(@PathVariable String username) {
        return profiles.getPublic(username);
    }
}
