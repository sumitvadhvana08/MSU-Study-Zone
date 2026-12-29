package com.msustudyzone.util;

import com.msustudyzone.exception.BadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests verifying strict PDF and PowerPoint (PPT/PPTX) file validation and magic bytes inspection.
 */
class FileValidationUtilTest {

    // Valid PDF starts with %PDF (0x25, 0x50, 0x44, 0x46)
    private static final byte[] VALID_PDF_HEADER = new byte[]{
            0x25, 0x50, 0x44, 0x46, 0x2D, 0x31, 0x2E, 0x35, 0x0A
    };

    // Valid PPT starts with OLE Compound header (0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1)
    private static final byte[] VALID_PPT_HEADER = new byte[]{
            (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1
    };

    // Valid PPTX starts with Zip PK header (0x50, 0x4B, 0x03, 0x04)
    private static final byte[] VALID_PPTX_HEADER = new byte[]{
            0x50, 0x4B, 0x03, 0x04, 0x14, 0x00, 0x06, 0x00
    };

    @Test
    @DisplayName("Should accept valid PDF file with correct extension, MIME type, and %PDF magic bytes")
    void shouldAcceptValidPdf() {
        MockMultipartFile validFile = new MockMultipartFile(
                "file",
                "lecture_notes.pdf",
                "application/pdf",
                VALID_PDF_HEADER
        );

        assertDoesNotThrow(() -> FileValidationUtil.validateDocument(validFile));
    }

    @Test
    @DisplayName("Should accept valid PPTX file with correct extension and PowerPoint OOXML entries")
    void shouldAcceptValidPptx() throws IOException {
        byte[] pptxBytes = createZip(
                new String[]{"[Content_Types].xml", "ppt/presentation.xml"}
        );
        MockMultipartFile validFile = new MockMultipartFile(
                "file",
                "presentation.pptx",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                pptxBytes
        );

        assertDoesNotThrow(() -> FileValidationUtil.validateDocument(validFile));
    }

    @Test
    @DisplayName("Should reject arbitrary ZIP file renamed to .pptx")
    void shouldRejectFakeZipAsPptx() throws IOException {
        byte[] fakeZip = createZip(new String[]{"readme.txt", "data/info.json"});
        MockMultipartFile spoofed = new MockMultipartFile(
                "file",
                "not_a_presentation.pptx",
                "application/vnd.openxmlformats-officedocument.presentationml.presentation",
                fakeZip
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> FileValidationUtil.validateDocument(spoofed));
        assertEquals("File signature verification failed: archive is not a valid PowerPoint (.pptx) presentation", ex.getMessage());
    }

    private byte[] createZip(String[] entryNames) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (String name : entryNames) {
                zos.putNextEntry(new ZipEntry(name));
                zos.write("<xml/>".getBytes());
                zos.closeEntry();
            }
        }
        return baos.toByteArray();
    }

    @Test
    @DisplayName("Should accept valid PPT file with correct extension and OLE magic bytes")
    void shouldAcceptValidPpt() {
        MockMultipartFile validFile = new MockMultipartFile(
                "file",
                "presentation.ppt",
                "application/vnd.ms-powerpoint",
                VALID_PPT_HEADER
        );

        assertDoesNotThrow(() -> FileValidationUtil.validateDocument(validFile));
    }

    @Test
    @DisplayName("Should reject file when original filename is neither PDF nor PPT/PPTX")
    void shouldRejectInvalidExtension() {
        MockMultipartFile exeFile = new MockMultipartFile(
                "file",
                "malicious.exe",
                "application/pdf",
                VALID_PDF_HEADER
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> FileValidationUtil.validateDocument(exeFile));
        assertEquals("Only PDF (.pdf) and PowerPoint (.ppt, .pptx) documents are permitted", ex.getMessage());
    }

    @Test
    @DisplayName("Should reject file when Content-Type does not match document format")
    void shouldRejectInvalidContentType() {
        MockMultipartFile textFile = new MockMultipartFile(
                "file",
                "notes.pdf",
                "text/plain",
                VALID_PDF_HEADER
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> FileValidationUtil.validateDocument(textFile));
        assertEquals("Invalid file content type: expected 'application/pdf', received 'text/plain'", ex.getMessage());
    }

    @Test
    @DisplayName("Should reject spoofed PDF file with fake extension but invalid header magic bytes")
    void shouldRejectSpoofedMagicBytes() {
        byte[] fakeBytes = "Hello this is a plain text file spoofing as a PDF".getBytes();
        MockMultipartFile spoofedFile = new MockMultipartFile(
                "file",
                "spoofed.pdf",
                "application/pdf",
                fakeBytes
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> FileValidationUtil.validateDocument(spoofedFile));
        assertEquals("File signature verification failed: file is not a valid PDF document", ex.getMessage());
    }

    @Test
    @DisplayName("Should sanitize filenames preventing path traversal")
    void shouldSanitizeFilenames() {
        assertEquals("notes.pdf", FileValidationUtil.sanitizeFileName("../../notes.pdf"));
        assertEquals("notes.pdf", FileValidationUtil.sanitizeFileName("..\\..\\notes.pdf"));
        assertEquals("lecture_unit1.pdf", FileValidationUtil.sanitizeFileName("lecture unit1.pdf"));
        assertEquals("slides_chapter1.pptx", FileValidationUtil.sanitizeFileName("slides chapter1.pptx"));
    }
}
