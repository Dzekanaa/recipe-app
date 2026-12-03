package com.slopandfries.backend.controller;

import com.slopandfries.backend.service.ProfilePictureStorage;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Serves uploaded files. Every upload gets a new name, so browsers may cache them for a long time.
@RestController
@RequiredArgsConstructor
public class FileController {

    private final ProfilePictureStorage pictures;

    @GetMapping("/api/files/profile-pictures/{name}")
    public ResponseEntity<Resource> profilePicture(@PathVariable String name) {
        Resource file = pictures.load(name);
        return ResponseEntity.ok()
                .contentType(ProfilePictureStorage.mediaType(name))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .body(file);
    }
}
