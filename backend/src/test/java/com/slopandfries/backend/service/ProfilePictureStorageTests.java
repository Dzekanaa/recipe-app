package com.slopandfries.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

class ProfilePictureStorageTests {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0};

    @TempDir
    Path dir;

    private ProfilePictureStorage storage;

    @BeforeEach
    void setUp() {
        storage = new ProfilePictureStorage(dir.toString());
    }

    @Test
    void storesPngUnderRandomNameAndLoadsIt() {
        String name = storage.store(new MockMultipartFile("file", "photo.jpg", "image/jpeg", PNG));

        // extension comes from the content, not from "photo.jpg"
        assertThat(name).endsWith(".png");
        assertThat(storage.load(name).exists()).isTrue();
    }

    @Test
    void rejectsFileThatIsNotAnImage() {
        MockMultipartFile text = new MockMultipartFile("file", "evil.png", "image/png", "hello".getBytes());

        assertThatThrownBy(() -> storage.store(text)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void refusesNamesItDidNotCreate() {
        assertThatThrownBy(() -> storage.load("../application.properties"))
                .isInstanceOf(ResponseStatusException.class);
    }
}
