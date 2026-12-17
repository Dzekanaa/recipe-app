package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class RecipeMediaStorageTests {

    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 1, 2, 3, 4};
    private static final byte[] MP4 = {0, 0, 0, 0x18, 'f', 't', 'y', 'p', 'i', 's', 'o', 'm'};
    private static final byte[] WEBM = {0x1A, 0x45, (byte) 0xDF, (byte) 0xA3, 1, 2, 3, 4};

    @TempDir
    Path dir;

    private RecipeMediaStorage storage;

    @BeforeEach
    void setUp() {
        storage = new RecipeMediaStorage(dir.toString());
    }

    @Test
    void storesPhotoUnderRandomName() {
        String name = storage.storePhoto(new MockMultipartFile("mainPhoto", "../evil.png", "image/png", JPG));

        assertThat(name).endsWith(".jpg"); // type comes from the content, not from the name
        assertThat(Files.exists(dir.resolve(name))).isTrue();
    }

    @Test
    void rejectsTextFileAsPhoto() {
        MockMultipartFile text = new MockMultipartFile("photos", "a.jpg", "image/jpeg", "hello".getBytes());

        assertThatThrownBy(() -> storage.storePhoto(text))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void rejectsPhotoAsVideo() {
        assertThatThrownBy(() -> storage.storeVideo(new MockMultipartFile("video", "v.mp4", "video/mp4", JPG)))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void storesMp4AndWebmVideos() {
        assertThat(storage.storeVideo(new MockMultipartFile("video", "a.mp4", "video/mp4", MP4))).endsWith(".mp4");
        assertThat(storage.storeVideo(new MockMultipartFile("video", "b.webm", "video/webm", WEBM))).endsWith(".webm");
    }

    @Test
    void loadRejectsNamesItDidNotGenerate() {
        assertThatThrownBy(() -> storage.load("../application.properties"))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(e -> assertThat(((ResponseStatusException) e).getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void deleteRemovesStoredFile() {
        String name = storage.storePhoto(new MockMultipartFile("mainPhoto", "a.jpg", "image/jpeg", JPG));

        storage.delete(name);

        assertThat(Files.exists(dir.resolve(name))).isFalse();
    }
}
