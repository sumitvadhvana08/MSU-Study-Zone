package com.msustudyzone.service;

import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Filesystem storage implementation storing PDFs with generated UUIDs
 * and preventing path traversal attacks.
 */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "local", matchIfMissing = true)
public class FileSystemStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(FileSystemStorageService.class);

    private final Path rootLocation;

    public FileSystemStorageService(@Value("${app.storage.upload-dir:./uploads/materials}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(rootLocation);
            log.info("Initialized secure storage directory at: {}", rootLocation);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize storage directory", e);
        }
    }

    @Override
    public String store(MultipartFile file) {
        if (file.isEmpty()) {
            throw new BadRequestException("Failed to store empty file");
        }

        // Determine file extension based on original file name
        String originalFilename = file.getOriginalFilename();
        String extension = ".pdf";
        if (originalFilename != null) {
            String lower = originalFilename.trim().toLowerCase();
            if (lower.endsWith(".pptx")) {
                extension = ".pptx";
            } else if (lower.endsWith(".ppt")) {
                extension = ".ppt";
            }
        }

        // Generate unpredictable UUID-based storage filename
        String storedFilename = UUID.randomUUID() + extension;
        Path destination = this.rootLocation.resolve(storedFilename).normalize();

        // Security check against directory traversal
        if (!destination.startsWith(this.rootLocation)) {
            throw new BadRequestException("Cannot store file outside current storage directory");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            log.info("Stored file successfully: {}", storedFilename);
            // Store relative filename only for portability across directories/machines
            return storedFilename;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store file: " + e.getMessage(), e);
        }
    }

    @Override
    public Resource loadAsResource(String storedFilePath) {
        try {
            Path file = resolveStoredPath(storedFilePath);

            // Ensure file path remains within storage boundary
            if (!file.startsWith(this.rootLocation)) {
                throw new BadRequestException("Access denied: invalid file path reference");
            }

            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                throw new ResourceNotFoundException("Could not read file: " + file.getFileName());
            }
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Could not resolve file URL: " + storedFilePath);
        }
    }

    @Override
    public void delete(String storedFilePath) {
        if (storedFilePath == null || storedFilePath.isBlank()) {
            return;
        }

        try {
            Path file = resolveStoredPath(storedFilePath);
            if (file.startsWith(this.rootLocation)) {
                boolean deleted = Files.deleteIfExists(file);
                if (deleted) {
                    log.info("Deleted physical file from storage: {}", file.getFileName());
                }
            } else {
                log.warn("Attempted to delete file outside storage boundary: {}", storedFilePath);
            }
        } catch (IOException e) {
            log.error("Failed to delete physical file {}: {}", storedFilePath, e.getMessage());
        }
    }

    private Path resolveStoredPath(String storedFilePath) {
        if (storedFilePath == null || storedFilePath.isBlank()) {
            throw new BadRequestException("Access denied: invalid file path reference");
        }
        Path candidate = Paths.get(storedFilePath);
        // Support both new relative filenames and legacy absolute paths inside rootLocation
        if (!candidate.isAbsolute()) {
            return this.rootLocation.resolve(candidate).normalize();
        }
        return candidate.normalize();
    }
}
