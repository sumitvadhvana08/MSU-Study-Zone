package com.msustudyzone.service;

import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Offline unit tests for SupabaseStorageService using a local loopback HTTP server.
 */
class SupabaseStorageServiceTest {

    private static final String FAKE_SECRET_KEY = "test-secret-key-should-not-leak";
    private static final String FAKE_JWT_KEY = "eyJhbGciOiJIUzI1NiJ9.eyJyb2xlIjoic2VydmljZV9yb2xlIn0.fake-signature";
    private static final String BUCKET = "study-materials";

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("Should fail fast when required Supabase config is missing")
    void shouldFailFastOnMissingConfig() {
        assertThrows(IllegalStateException.class,
                () -> new SupabaseStorageService("", FAKE_SECRET_KEY, BUCKET, RestClient.create()));
        assertThrows(IllegalStateException.class,
                () -> new SupabaseStorageService("https://example.supabase.co", "   ", BUCKET, RestClient.create()));
        assertThrows(IllegalStateException.class,
                () -> new SupabaseStorageService("https://example.supabase.co", FAKE_SECRET_KEY, "../bad", RestClient.create()));
    }

    @Test
    @DisplayName("Should upload PDF to private bucket and return flat UUID object path")
    void shouldUploadAndReturnObjectPath() {
        AtomicReference<String> seenMethod = new AtomicReference<>();
        AtomicReference<String> seenPath = new AtomicReference<>();
        AtomicReference<String> seenApiKey = new AtomicReference<>();
        AtomicReference<String> seenAuth = new AtomicReference<>();
        AtomicReference<String> seenContentType = new AtomicReference<>();
        AtomicReference<String> seenUpsert = new AtomicReference<>();
        AtomicReference<byte[]> seenBody = new AtomicReference<>();

        server.createContext("/storage/v1/object/", exchange -> {
            seenMethod.set(exchange.getRequestMethod());
            seenPath.set(exchange.getRequestURI().getPath());
            seenApiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            seenAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            seenContentType.set(exchange.getRequestHeaders().getFirst("Content-Type"));
            seenUpsert.set(exchange.getRequestHeaders().getFirst("x-upsert"));
            seenBody.set(exchange.getRequestBody().readAllBytes());
            byte[] resp = "{\"Key\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();

        SupabaseStorageService service = new SupabaseStorageService(baseUrl + "/", FAKE_JWT_KEY, BUCKET, RestClient.create());
        byte[] pdfBytes = "%PDF-1.5\ntest".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", pdfBytes);

        String storedPath = service.store(file);

        assertTrue(storedPath.endsWith(".pdf"));
        assertFalse(storedPath.contains("/"));
        assertFalse(storedPath.contains("\\"));
        assertEquals("POST", seenMethod.get());
        assertEquals("/storage/v1/object/" + BUCKET + "/" + storedPath, seenPath.get());
        assertEquals(FAKE_JWT_KEY, seenApiKey.get());
        assertEquals("Bearer " + FAKE_JWT_KEY, seenAuth.get());
        assertEquals("application/pdf", seenContentType.get());
        assertEquals("false", seenUpsert.get());
        assertArrayEquals(pdfBytes, seenBody.get());
    }

    @Test
    @DisplayName("Should download object from authenticated private bucket endpoint")
    void shouldDownloadObject() {
        byte[] expected = "%PDF-1.7\nprivate-doc".getBytes(StandardCharsets.UTF_8);
        AtomicReference<String> seenPath = new AtomicReference<>();
        AtomicReference<String> seenApiKey = new AtomicReference<>();
        AtomicReference<String> seenAuth = new AtomicReference<>();

        server.createContext("/storage/v1/object/authenticated/", exchange -> {
            seenPath.set(exchange.getRequestURI().getPath());
            seenApiKey.set(exchange.getRequestHeaders().getFirst("apikey"));
            seenAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.sendResponseHeaders(200, expected.length);
            exchange.getResponseBody().write(expected);
            exchange.close();
        });
        server.start();

        SupabaseStorageService service = new SupabaseStorageService(baseUrl, FAKE_SECRET_KEY, BUCKET, RestClient.create());
        Resource resource = service.loadAsResource("abc-123.pdf");

        assertEquals("/storage/v1/object/authenticated/" + BUCKET + "/abc-123.pdf", seenPath.get());
        assertEquals(FAKE_SECRET_KEY, seenApiKey.get());
        assertEquals(null, seenAuth.get());
        assertEquals("abc-123.pdf", resource.getFilename());
        try {
            assertArrayEquals(expected, resource.getInputStream().readAllBytes());
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }

    @Test
    @DisplayName("Should map 404 download response to ResourceNotFoundException without leaking key")
    void shouldMapNotFoundWithoutLeakingKey() {
        server.createContext("/storage/v1/object/authenticated/", exchange -> {
            exchange.sendResponseHeaders(404, 0);
            exchange.close();
        });
        server.start();

        SupabaseStorageService service = new SupabaseStorageService(baseUrl, FAKE_SECRET_KEY, BUCKET, RestClient.create());
        ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
                () -> service.loadAsResource("missing.pdf"));
        assertFalse(ex.getMessage().contains(FAKE_SECRET_KEY));
    }

    @Test
    @DisplayName("Should reject upload error without leaking service role key")
    void shouldNotLeakKeyOnUploadFailure() {
        server.createContext("/storage/v1/object/", exchange -> {
            byte[] resp = FAKE_SECRET_KEY.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();

        SupabaseStorageService service = new SupabaseStorageService(baseUrl, FAKE_SECRET_KEY, BUCKET, RestClient.create());
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", "%PDF-1.4".getBytes(StandardCharsets.UTF_8));

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> service.store(file));
        assertTrue(ex.getMessage().contains("500"));
        assertFalse(ex.getMessage().contains(FAKE_SECRET_KEY));
    }

    @Test
    @DisplayName("Should delete object via DELETE endpoint")
    void shouldDeleteObject() {
        AtomicReference<String> seenMethod = new AtomicReference<>();
        AtomicReference<String> seenPath = new AtomicReference<>();

        server.createContext("/storage/v1/object/", exchange -> {
            seenMethod.set(exchange.getRequestMethod());
            seenPath.set(exchange.getRequestURI().getPath());
            exchange.sendResponseHeaders(200, 0);
            exchange.close();
        });
        server.start();

        SupabaseStorageService service = new SupabaseStorageService(baseUrl, FAKE_SECRET_KEY, BUCKET, RestClient.create());
        service.delete("old-file.pdf");

        assertEquals("DELETE", seenMethod.get());
        assertEquals("/storage/v1/object/" + BUCKET + "/old-file.pdf", seenPath.get());
    }

    @Test
    @DisplayName("Should reject path traversal and absolute paths on download")
    void shouldRejectInvalidPaths() {
        server.start();
        SupabaseStorageService service = new SupabaseStorageService(baseUrl, FAKE_SECRET_KEY, BUCKET, RestClient.create());

        assertThrows(BadRequestException.class, () -> service.loadAsResource("../secret.pdf"));
        assertThrows(BadRequestException.class, () -> service.loadAsResource("/etc/passwd"));
        assertThrows(BadRequestException.class, () -> service.loadAsResource("folder\\file.pdf"));
        assertThrows(BadRequestException.class, () -> service.loadAsResource("file.pdf?token=x"));
    }
}
