package com.slopandfries.backend.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

// Saves recipe photos and videos on disk (app.storage.recipe-media-dir) under a random name.
// Like ProfilePictureStorage, the type is detected from the file content, not from the name.
// Files are streamed to disk, so a 50 MB video is not loaded into memory.
@Service
public class RecipeMediaStorage {

    public static final String URL_PREFIX = "/api/files/recipe-media/";
    public static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;
    public static final long MAX_VIDEO_BYTES = 50L * 1024 * 1024;

    // only names this class generates: <uuid>.<ext> (blocks "../" tricks)
    private static final Pattern FILE_NAME =
            Pattern.compile("[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}\\.(jpg|png|webp|mp4|webm)");

    private final Path directory;

    public RecipeMediaStorage(@Value("${app.storage.recipe-media-dir:uploads/recipe-media}") String directory) {
        this.directory = Path.of(directory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directory);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create directory " + this.directory, e);
        }
    }

    // returns the stored file name
    public String storePhoto(MultipartFile file) {
        return store(file, MAX_PHOTO_BYTES, ProfilePictureStorage::detectExtension,
                "is larger than 5 MB", "is not a JPG, PNG or WebP picture");
    }

    // returns the stored file name
    public String storeVideo(MultipartFile file) {
        return store(file, MAX_VIDEO_BYTES, RecipeMediaStorage::detectVideoExtension,
                "is larger than 50 MB", "is not an MP4 or WebM video");
    }

    public Resource load(String name) {
        if (!isValidName(name) || !Files.isRegularFile(directory.resolve(name))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "File not found.");
        }
        return new FileSystemResource(directory.resolve(name));
    }

    public void delete(String name) {
        if (!isValidName(name)) return;
        try {
            Files.deleteIfExists(directory.resolve(name));
        } catch (IOException ignored) {
            // a leftover file is harmless
        }
    }

    public static MediaType mediaType(String name) {
        if (name.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (name.endsWith(".webp")) return MediaType.parseMediaType("image/webp");
        if (name.endsWith(".mp4")) return MediaType.parseMediaType("video/mp4");
        if (name.endsWith(".webm")) return MediaType.parseMediaType("video/webm");
        return MediaType.IMAGE_JPEG;
    }

    static boolean isValidName(String name) {
        return name != null && FILE_NAME.matcher(name).matches();
    }

    // MP4 (and other ISO media files): bytes 4-7 are "ftyp"; WebM (Matroska/EBML): 1A 45 DF A3
    static String detectVideoExtension(byte[] b) {
        if (b.length >= 8 && b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p') {
            return "mp4";
        }
        if (b.length >= 4 && (b[0] & 0xFF) == 0x1A && (b[1] & 0xFF) == 0x45
                && (b[2] & 0xFF) == 0xDF && (b[3] & 0xFF) == 0xA3) {
            return "webm";
        }
        return null;
    }

    private String store(MultipartFile file, long maxBytes, Function<byte[], String> detector,
                         String tooLarge, String wrongType) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The file is empty.");
        }
        String label = describe(file);
        if (file.getSize() > maxBytes) {
            throw new ResponseStatusException(HttpStatus.CONTENT_TOO_LARGE, label + " " + tooLarge + ".");
        }
        try {
            byte[] header;
            try (InputStream in = file.getInputStream()) {
                header = in.readNBytes(16);
            }
            String extension = detector.apply(header);
            if (extension == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, label + " " + wrongType + ".");
            }
            String name = UUID.randomUUID() + "." + extension;
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, directory.resolve(name));
            }
            return name;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    label + " could not be saved. Please try again.", e);
        }
    }

    private static String describe(MultipartFile file) {
        String name = file.getOriginalFilename();
        return name == null || name.isBlank() ? "The file" : "\"" + name + "\"";
    }
}
