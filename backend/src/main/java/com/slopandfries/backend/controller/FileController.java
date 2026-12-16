package com.slopandfries.backend.controller;

import com.slopandfries.backend.service.ProfilePictureStorage;
import com.slopandfries.backend.service.RecipeMediaStorage;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

// Serves uploaded files. Every upload gets a new name, so browsers may cache them for a long time.
// Returning a Resource also supports "Range" requests, so videos can be seeked in the browser.
@RestController
@RequiredArgsConstructor
public class FileController {

    private final ProfilePictureStorage pictures;
    private final RecipeMediaStorage recipeMedia;

    @GetMapping("/api/files/profile-pictures/{name}")
    public ResponseEntity<Resource> profilePicture(@PathVariable String name) {
        return serve(pictures.load(name), ProfilePictureStorage.mediaType(name));
    }

    @GetMapping("/api/files/recipe-media/{name}")
    public ResponseEntity<Resource> recipeMedia(@PathVariable String name) {
        return serve(recipeMedia.load(name), RecipeMediaStorage.mediaType(name));
    }

    private static ResponseEntity<Resource> serve(Resource file, MediaType type) {
        return ResponseEntity.ok()
                .contentType(type)
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic())
                .header("X-Content-Type-Options", "nosniff")
                .body(file);
    }
}
