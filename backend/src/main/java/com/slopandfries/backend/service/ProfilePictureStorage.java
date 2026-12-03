package com.slopandfries.backend.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

// Saves profile pictures on disk (app.storage.profile-pictures-dir) under a random name.
// The type is detected from the file content, not from the name the browser sent.
@Service
public class ProfilePictureStorage {

    public static final long MAX_SIZE_BYTES = 5L * 1024 * 1024;

    // only names this class generates: <uuid>.jpg|png|webp (blocks "../" tricks)
    private static final Pattern FILE_NAME = Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(jpg|png|webp)");

    private final Path directory;

    public ProfilePictureStorage(@Value("${app.storage.profile-pictures-dir:uploads/profile-pictures}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directory);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create directory " + this.directory, e);
        }
    }

    // returns the stored file name
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw badRequest("Choose a picture to upload.");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE,
                    "The picture is too large. The maximum size is 5 MB.");
        }
        try {
            byte[] bytes = file.getBytes();
            String extension = detectExtension(bytes);
            if (extension == null) {
                throw badRequest("Only JPG, PNG and WebP pictures are allowed.");
            }
            String name = UUID.randomUUID() + "." + extension;
            Files.write(directory.resolve(name), bytes, StandardOpenOption.CREATE_NEW);
            return name;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "The picture could not be saved. Please try again.", e);
        }
    }

    public Resource load(String name) {
        if (!isValidName(name) || !Files.isRegularFile(directory.resolve(name))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Picture not found.");
        }
        return new FileSystemResource(directory.resolve(name));
    }

    public void delete(String name) {
        if (!isValidName(name)) return;
        try {
            Files.deleteIfExists(directory.resolve(name));
        } catch (IOException ignored) {
            // a leftover file is harmless, the user already has the new picture
        }
    }

    public static MediaType mediaType(String name) {
        if (name.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (name.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        return MediaType.IMAGE_JPEG;
    }

    static boolean isValidName(String name) {
        return name != null && FILE_NAME.matcher(name).matches();
    }

    // checks the first bytes ("magic numbers") of the file
    static String detectExtension(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "jpg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A) {
            return "png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "webp";
        }
        return null;
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
