package com.kishore.findit.service;

import com.kishore.findit.exception.InvalidFileException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.UUID;

/**
 * Saves item photos as files in the uploads folder.
 *
 * Safety rules:
 *  - only JPEG, PNG and WebP are accepted;
 *  - the type is decided by looking at the first bytes of the file
 *    (its "signature"), not by the file name or the Content-Type header,
 *    because both of those can be faked by the sender;
 *  - the file is saved under a random name, so the name chosen by the
 *    user is never used on the server's disk.
 */
@Service
public class ImageStorageService {

    private static final Logger log = LoggerFactory.getLogger(ImageStorageService.class);

    public static final long MAX_SIZE_BYTES = 2L * 1024 * 1024; // 2 MB

    private final Path uploadDirectory;

    public ImageStorageService(@Value("${app.upload.dir:uploads}") String uploadDirectory) {
        this.uploadDirectory = Paths.get(uploadDirectory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadDirectory);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not create the upload folder", exception);
        }
    }

    /** Validates and saves the file. Returns the stored file name, e.g. "3f2a...c1.png". */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Please choose an image file");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new InvalidFileException("Image must be 2 MB or smaller");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException exception) {
            throw new InvalidFileException("The image could not be read");
        }

        String extension = detectExtension(bytes)
                .orElseThrow(() -> new InvalidFileException("Only JPEG, PNG or WebP images are allowed"));

        String filename = UUID.randomUUID() + "." + extension;
        try {
            Files.write(uploadDirectory.resolve(filename), bytes);
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not save the image", exception);
        }
        return filename;
    }

    /** The stored file, or empty if it is missing. */
    public Optional<Path> find(String filename) {
        if (filename == null || filename.isBlank()) {
            return Optional.empty();
        }
        Path path = uploadDirectory.resolve(filename).normalize();
        // Never read anything outside the uploads folder.
        if (!path.startsWith(uploadDirectory) || !Files.isRegularFile(path)) {
            return Optional.empty();
        }
        return Optional.of(path);
    }

    public void delete(String filename) {
        find(filename).ifPresent(path -> {
            try {
                Files.deleteIfExists(path);
            } catch (IOException exception) {
                log.warn("Could not delete image file {}", path, exception);
            }
        });
    }

    public static MediaType mediaTypeFor(String filename) {
        String lower = filename.toLowerCase();
        if (lower.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (lower.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        return MediaType.IMAGE_JPEG;
    }

    /** Recognises the image type from its first bytes. */
    static Optional<String> detectExtension(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return Optional.of("jpg");
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return Optional.of("png");
        }
        if (bytes.length >= 12
                && "RIFF".equals(new String(bytes, 0, 4, StandardCharsets.US_ASCII))
                && "WEBP".equals(new String(bytes, 8, 4, StandardCharsets.US_ASCII))) {
            return Optional.of("webp");
        }
        return Optional.empty();
    }
}
