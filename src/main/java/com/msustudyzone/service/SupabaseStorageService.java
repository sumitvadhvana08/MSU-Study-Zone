package com.msustudyzone.service;

import com.msustudyzone.exception.BadRequestException;
import com.msustudyzone.exception.ResourceNotFoundException;
import com.msustudyzone.exception.StorageException;
import com.msustudyzone.util.FileValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Supabase Storage implementation of StorageService targeting a PRIVATE bucket.
 * Stores only object paths (e.g. "<uuid>.pdf") in the database, never local disk paths.
 * Uses the backend-only service role / secret key; never exposes it to clients or logs.
 */
@Service
@ConditionalOnProperty(name = "app.storage.provider", havingValue = "supabase")
public class SupabaseStorageService implements StorageService {

    private static final Logger log = LoggerFactory.getLogger(SupabaseStorageService.class);
    private static final Pattern SAFE_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9._-]+$");

    private final String supabaseUrl;
    private final String serviceRoleKey;
    private final String bucket;
    private final RestClient restClient;

    @Autowired
    public SupabaseStorageService(
            @Value("${app.storage.supabase.url:}") String supabaseUrl,
            @Value("${app.storage.supabase.service-role-key:}") String serviceRoleKey,
            @Value("${app.storage.supabase.bucket:study-materials}") String bucket) {
        this(supabaseUrl, serviceRoleKey, bucket, RestClient.create());
    }

    SupabaseStorageService(String supabaseUrl, String serviceRoleKey, String bucket, RestClient restClient) {
        if (supabaseUrl == null || supabaseUrl.isBlank()) {
            throw new IllegalStateException("SUPABASE_URL must be configured when STORAGE_PROVIDER=supabase");
        }
        if (serviceRoleKey == null || serviceRoleKey.isBlank()) {
            throw new IllegalStateException("SUPABASE_SERVICE_ROLE_KEY must be configured when STORAGE_PROVIDER=supabase");
        }
        if (bucket == null || bucket.isBlank() || !SAFE_NAME_PATTERN.matcher(bucket.trim()).matches()) {
            throw new IllegalStateException("SUPABASE_BUCKET must be configured with a valid bucket name when STORAGE_PROVIDER=supabase");
        }

        this.supabaseUrl = stripTrailingSlash(supabaseUrl.trim());
        this.serviceRoleKey = serviceRoleKey.trim();
        this.bucket = bucket.trim();
        this.restClient = restClient;
        log.info("Initialized Supabase Storage provider for private bucket '{}'", this.bucket);
    }

    @Override
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Failed to store empty file");
        }

        String extension = resolveExtension(file.getOriginalFilename());
        String objectPath = UUID.randomUUID() + extension;
        MediaType mediaType = FileValidationUtil.determineMediaType(objectPath);

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read uploaded file bytes", e);
        }

        String uploadUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + objectPath;

        try {
            RestClient.RequestBodySpec request = restClient.post()
                    .uri(uploadUrl)
                    .contentType(mediaType)
                    .header("apikey", serviceRoleKey)
                    .header("x-upsert", "false");

            if (isJwtKey(serviceRoleKey)) {
                request.header("Authorization", "Bearer " + serviceRoleKey);
            }

            request.body(content)
                    .retrieve()
                    .toBodilessEntity();

            log.info("Uploaded object '{}' to Supabase bucket '{}'", objectPath, bucket);
            return objectPath;
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            String safeBody = sanitizeForLog(e.getResponseBodyAsString());
            log.error("Supabase Storage upload failed for '{}' with HTTP status {} body={}", objectPath, status, safeBody);
            throw new StorageException("Failed to upload file to Supabase Storage (HTTP " + status + ")", e);
        } catch (Exception e) {
            String safeDetail = describeRootCause(e);
            log.error("Supabase Storage upload error for '{}': {}", objectPath, safeDetail, e);
            throw new StorageException("Failed to upload file to Supabase Storage: " + safeDetail, e);
        }
    }

    @Override
    public Resource loadAsResource(String storedFilePath) {
        String objectPath = validateObjectPath(storedFilePath);
        String downloadUrl = supabaseUrl + "/storage/v1/object/authenticated/" + bucket + "/" + objectPath;

        try {
            RestClient.RequestHeadersSpec<?> request = restClient.get()
                    .uri(downloadUrl)
                    .header("apikey", serviceRoleKey);

            if (isJwtKey(serviceRoleKey)) {
                request.header("Authorization", "Bearer " + serviceRoleKey);
            }

            byte[] data = request.retrieve().body(byte[].class);
            if (data == null) {
                throw new ResourceNotFoundException("Could not read file: " + objectPath);
            }

            return new NamedByteArrayResource(data, objectPath);
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 404 || status == 400) {
                throw new ResourceNotFoundException("File not found in storage: " + objectPath);
            }
            String safeBody = sanitizeForLog(e.getResponseBodyAsString());
            log.error("Supabase Storage download failed for '{}' with HTTP status {} body={}", objectPath, status, safeBody);
            throw new StorageException("Failed to download file from Supabase Storage (HTTP " + status + ")", e);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            String safeDetail = describeRootCause(e);
            log.error("Supabase Storage download error for '{}': {}", objectPath, safeDetail, e);
            throw new StorageException("Failed to download file from Supabase Storage: " + safeDetail, e);
        }
    }

    @Override
    public void delete(String storedFilePath) {
        if (storedFilePath == null || storedFilePath.isBlank()) {
            return;
        }

        String objectPath;
        try {
            objectPath = validateObjectPath(storedFilePath);
        } catch (BadRequestException e) {
            log.warn("Refusing to delete invalid storage object path");
            return;
        }

        String deleteUrl = supabaseUrl + "/storage/v1/object/" + bucket + "/" + objectPath;

        try {
            RestClient.RequestHeadersSpec<?> request = restClient.delete()
                    .uri(deleteUrl)
                    .header("apikey", serviceRoleKey);

            if (isJwtKey(serviceRoleKey)) {
                request.header("Authorization", "Bearer " + serviceRoleKey);
            }

            request.retrieve().toBodilessEntity();
            log.info("Deleted object '{}' from Supabase bucket '{}'", objectPath, bucket);
        } catch (RestClientResponseException e) {
            log.warn("Supabase Storage delete failed for '{}' with HTTP status {}", objectPath, e.getStatusCode().value());
        } catch (Exception e) {
            log.warn("Supabase Storage delete error for '{}': {}", objectPath, e.getClass().getSimpleName());
        }
    }

    private String validateObjectPath(String storedFilePath) {
        if (storedFilePath == null || storedFilePath.isBlank()) {
            throw new BadRequestException("Access denied: invalid file path reference");
        }

        String trimmed = storedFilePath.trim();
        if (trimmed.contains("..") || trimmed.startsWith("/") || trimmed.contains("\\")) {
            throw new BadRequestException("Access denied: invalid file path reference");
        }

        // Only allow flat safe object filenames (no query strings, fragments, or nested traversal)
        if (!SAFE_NAME_PATTERN.matcher(trimmed).matches()) {
            throw new BadRequestException("Access denied: invalid file path reference");
        }

        return trimmed;
    }

    private String resolveExtension(String originalFilename) {
        if (originalFilename != null) {
            String lower = originalFilename.trim().toLowerCase();
            if (lower.endsWith(".pptx")) {
                return ".pptx";
            } else if (lower.endsWith(".ppt")) {
                return ".ppt";
            }
        }
        return ".pdf";
    }

    private boolean isJwtKey(String key) {
        return key.startsWith("eyJ") && key.chars().filter(ch -> ch == '.').count() == 2;
    }

    private String stripTrailingSlash(String url) {
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    private String describeRootCause(Throwable error) {
        Throwable root = error;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String type = root.getClass().getSimpleName();
        String msg = sanitizeForLog(root.getMessage());
        return msg.isEmpty() ? type : type + " - " + msg;
    }

    private String sanitizeForLog(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String cleaned = text.replace(serviceRoleKey, "[REDACTED]");
        cleaned = cleaned.replaceAll("\\s+", " ").trim();
        return cleaned.length() > 240 ? cleaned.substring(0, 240) + "..." : cleaned;
    }

    private static final class NamedByteArrayResource extends ByteArrayResource {
        private final String filename;

        private NamedByteArrayResource(byte[] byteArray, String filename) {
            super(byteArray);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
