package com.msustudyzone.service;

import com.msustudyzone.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for FileSystemStorageService relative path storage and legacy path support.
 */
class FileSystemStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storesRelativeFilenameAndLoadsRelativeOrLegacyAbsolutePath() throws IOException {
        FileSystemStorageService service = new FileSystemStorageService(tempDir.toString());
        service.init();

        byte[] content = "%PDF-1.4\nhello".getBytes();
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", content);

        String stored = service.store(file);
        assertTrue(stored.endsWith(".pdf"));
        assertFalse(stored.contains("/"));
        assertFalse(stored.contains("\\"));

        Resource rel = service.loadAsResource(stored);
        try (var in = rel.getInputStream()) {
            assertArrayEquals(content, in.readAllBytes());
        }

        Path absPath = tempDir.resolve(stored).toAbsolutePath().normalize();
        Resource abs = service.loadAsResource(absPath.toString());
        try (var in = abs.getInputStream()) {
            assertArrayEquals(content, in.readAllBytes());
        }

        assertThrows(BadRequestException.class, () -> service.loadAsResource("../outside.pdf"));

        service.delete(stored);
        assertFalse(Files.exists(absPath));
    }
}
