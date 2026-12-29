package com.msustudyzone.util;

import com.msustudyzone.exception.BadRequestException;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Security utility for strictly validating PDF and PowerPoint (PPT/PPTX) file uploads.
 * Enforces size limits, extension rules, MIME types, and binary file signatures (magic bytes).
 */
public final class FileValidationUtil {

    private FileValidationUtil() {
    }

    public static final long MAX_FILE_SIZE_BYTES = 20 * 1024 * 1024; // 20 MB

    // Magic Bytes signatures:
    private static final byte[] PDF_MAGIC = new byte[]{0x25, 0x50, 0x44, 0x46}; // %PDF
    private static final byte[] PPT_MAGIC = new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1}; // OLE Compound File
    private static final byte[] PPTX_MAGIC = new byte[]{0x50, 0x4B, 0x03, 0x04}; // PK.. (Zip Archive)

    private static final Set<String> ALLOWED_PDF_MIMES = Set.of(
            "application/pdf"
    );

    private static final Set<String> ALLOWED_PPT_MIMES = Set.of(
            "application/vnd.ms-powerpoint",
            "application/powerpoint",
            "application/x-mspowerpoint",
            "application/octet-stream"
    );

    private static final Set<String> ALLOWED_PPTX_MIMES = Set.of(
            "application/vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/x-vnd.openxmlformats-officedocument.presentationml.presentation",
            "application/zip",
            "application/octet-stream"
    );

    /**
     * Validates that the uploaded file is a genuine PDF or PPT/PPTX document meeting security criteria.
     *
     * @param file Incoming multipart file
     * @throws BadRequestException if any security check fails
     */
    public static void validateDocument(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Uploaded file cannot be null or empty");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("File size exceeds the 20 MB maximum limit");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BadRequestException("Uploaded file has no filename");
        }

        String lowerName = originalFilename.trim().toLowerCase();
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase().trim() : "";

        if (lowerName.endsWith(".pdf")) {
            validatePdfDetails(file, contentType);
        } else if (lowerName.endsWith(".pptx")) {
            validatePptxDetails(file, contentType);
        } else if (lowerName.endsWith(".ppt")) {
            validatePptDetails(file, contentType);
        } else {
            throw new BadRequestException("Only PDF (.pdf) and PowerPoint (.ppt, .pptx) documents are permitted");
        }
    }

    /**
     * Backward-compatible alias for validateDocument.
     */
    public static void validatePdf(MultipartFile file) {
        validateDocument(file);
    }

    private static void validatePdfDetails(MultipartFile file, String contentType) {
        if (!contentType.isEmpty() && !ALLOWED_PDF_MIMES.contains(contentType)) {
            throw new BadRequestException("Invalid file content type: expected 'application/pdf', received '" + contentType + "'");
        }

        byte[] header = new byte[4];
        try (InputStream is = file.getInputStream()) {
            int bytesRead = is.read(header);
            if (bytesRead < 4 || !Arrays.equals(header, PDF_MAGIC)) {
                throw new BadRequestException("File signature verification failed: file is not a valid PDF document");
            }
        } catch (IOException e) {
            throw new BadRequestException("Unable to inspect uploaded file: " + e.getMessage());
        }
    }

    private static void validatePptDetails(MultipartFile file, String contentType) {
        if (!contentType.isEmpty() && !ALLOWED_PPT_MIMES.contains(contentType)) {
            throw new BadRequestException("Invalid file content type: expected PowerPoint PPT type, received '" + contentType + "'");
        }

        byte[] header = new byte[8];
        try (InputStream is = file.getInputStream()) {
            int bytesRead = is.read(header);
            if (bytesRead < 8 || !Arrays.equals(header, PPT_MAGIC)) {
                throw new BadRequestException("File signature verification failed: file is not a valid PowerPoint (.ppt) document");
            }
        } catch (IOException e) {
            throw new BadRequestException("Unable to inspect uploaded file: " + e.getMessage());
        }
    }

    private static void validatePptxDetails(MultipartFile file, String contentType) {
        if (!contentType.isEmpty() && !ALLOWED_PPTX_MIMES.contains(contentType)) {
            throw new BadRequestException("Invalid file content type: expected PowerPoint PPTX type, received '" + contentType + "'");
        }

        byte[] header = new byte[4];
        try (InputStream is = file.getInputStream()) {
            int bytesRead = is.read(header);
            if (bytesRead < 4 || !Arrays.equals(header, PPTX_MAGIC)) {
                throw new BadRequestException("File signature verification failed: file is not a valid PowerPoint (.pptx) document");
            }
        } catch (IOException e) {
            throw new BadRequestException("Unable to inspect uploaded file: " + e.getMessage());
        }

        // Verify the ZIP archive actually contains PowerPoint OOXML entries (not an arbitrary .zip)
        boolean hasContentTypes = false;
        boolean hasPresentationEntry = false;
        try (ZipInputStream zis = new ZipInputStream(file.getInputStream())) {
            ZipEntry entry;
            int entriesChecked = 0;
            while ((entry = zis.getNextEntry()) != null && entriesChecked < 500) {
                entriesChecked++;
                String name = entry.getName();
                if ("[Content_Types].xml".equals(name)) {
                    hasContentTypes = true;
                } else if (name != null && name.startsWith("ppt/")) {
                    hasPresentationEntry = true;
                }
                if (hasContentTypes && hasPresentationEntry) {
                    break;
                }
            }
        } catch (IOException e) {
            throw new BadRequestException("File signature verification failed: corrupted or invalid PowerPoint (.pptx) archive");
        }

        if (!hasContentTypes || !hasPresentationEntry) {
            throw new BadRequestException("File signature verification failed: archive is not a valid PowerPoint (.pptx) presentation");
        }
    }

    /**
     * Resolves the appropriate MediaType based on the document extension.
     */
    public static MediaType determineMediaType(String fileName) {
        if (fileName == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        } else if (lower.endsWith(".pptx")) {
            return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.presentationml.presentation");
        } else if (lower.endsWith(".ppt")) {
            return MediaType.parseMediaType("application/vnd.ms-powerpoint");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    /**
     * Sanitizes original filename to prevent path traversal vulnerabilities while preserving extension.
     */
    public static String sanitizeFileName(String fileName) {
        if (fileName == null) {
            return "document.pdf";
        }
        // Keep only the basename after the last forward or backward slash
        String baseName = fileName.trim();
        int lastSlash = Math.max(baseName.lastIndexOf('/'), baseName.lastIndexOf('\\'));
        if (lastSlash >= 0) {
            baseName = baseName.substring(lastSlash + 1);
        }
        String clean = baseName.replaceAll("[^a-zA-Z0-9._-]", "_").trim();
        // Strip leading dots to avoid hidden files or residual traversal dots
        clean = clean.replaceAll("^\\.+", "");
        if (clean.isEmpty()) {
            return "document.pdf";
        }
        return clean;
    }
}
