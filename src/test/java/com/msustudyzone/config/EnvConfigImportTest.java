package com.msustudyzone.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.env.PropertiesPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.FileSystemResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that Spring Boot's properties loader parses .env syntax and that
 * application.properties configures optional .env import.
 */
class EnvConfigImportTest {

    @TempDir
    Path tempDir;

    @Test
    void applicationPropertiesImportsOptionalDotEnv() throws IOException {
        Path props = Path.of("src/main/resources/application.properties");
        String content = Files.readString(props);
        assertTrue(content.contains("spring.config.import=optional:file:.env[.properties]"));
        assertTrue(content.contains("spring.datasource.url=${DB_URL:"));
        assertTrue(content.contains("spring.datasource.username=${DB_USERNAME:"));
        assertTrue(content.contains("spring.datasource.password=${DB_PASSWORD:"));
    }

    @Test
    void propertiesLoaderReadsDummyDotEnvFile() throws IOException {
        Path dummyEnv = tempDir.resolve(".env");
        Files.writeString(dummyEnv, """
                # Dummy test file
                DB_URL=jdbc:postgresql://localhost:5432/demo?sslmode=require
                STORAGE_PROVIDER=supabase
                SUPABASE_BUCKET=study-materials
                """);

        PropertiesPropertySourceLoader loader = new PropertiesPropertySourceLoader();
        List<PropertySource<?>> sources = loader.load("testEnv", new FileSystemResource(dummyEnv));
        assertFalse(sources.isEmpty());
        assertEquals("jdbc:postgresql://localhost:5432/demo?sslmode=require", sources.get(0).getProperty("DB_URL"));
        assertEquals("supabase", sources.get(0).getProperty("STORAGE_PROVIDER"));
        assertEquals("study-materials", sources.get(0).getProperty("SUPABASE_BUCKET"));
    }
}
