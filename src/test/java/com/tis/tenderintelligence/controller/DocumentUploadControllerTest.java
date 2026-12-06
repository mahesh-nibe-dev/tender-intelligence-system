package com.tis.tenderintelligence.controller;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "tis.upload.max-file-size-bytes=2048")
class DocumentUploadControllerTest {

    private static final String UPLOAD_URL = "/api/v1/documents/upload";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void uploadValidPdfReturnsStructuredSuccessResponse() throws Exception {
        byte[] content = "%PDF-1.7\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile file = new MockMultipartFile("file", "tender.pdf", "application/pdf", content);

        mockMvc.perform(multipart(UPLOAD_URL).file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.message").value("Document uploaded and validated successfully"))
                .andExpect(jsonPath("$.document.originalFileName").value("tender.pdf"))
                .andExpect(jsonPath("$.document.format").value("PDF"))
                .andExpect(jsonPath("$.document.sizeInBytes").value(content.length));
    }

    @Test
    void uploadValidXlsxReturnsStructuredSuccessResponse() throws Exception {
        byte[] content = createValidXlsxBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "pump-schedule.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                content);

        mockMvc.perform(multipart(UPLOAD_URL).file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.document.originalFileName").value("pump-schedule.xlsx"))
                .andExpect(jsonPath("$.document.format").value("XLSX"))
                .andExpect(jsonPath("$.document.sizeInBytes").value(content.length));
    }

    @Test
    void uploadValidXlsReturnsStructuredSuccessResponse() throws Exception {
        byte[] content = createOle2HeaderBytes();
        MockMultipartFile file = new MockMultipartFile(
                "file", "legacy-tender.xls", "application/vnd.ms-excel", content);

        mockMvc.perform(multipart(UPLOAD_URL).file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.document.originalFileName").value("legacy-tender.xls"))
                .andExpect(jsonPath("$.document.format").value("XLS"))
                .andExpect(jsonPath("$.document.sizeInBytes").value(content.length));
    }

    @Test
    void uploadMissingFileReturnsBadRequest() throws Exception {
        mockMvc.perform(multipart(UPLOAD_URL))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("MISSING_FILE"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.path").value(UPLOAD_URL));
    }

    @Test
    void uploadEmptyFileReturnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

        mockMvc.perform(multipart(UPLOAD_URL).file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("EMPTY_FILE"))
                .andExpect(jsonPath("$.path").value(UPLOAD_URL));
    }

    @Test
    void uploadUnsupportedExtensionReturnsUnsupportedMediaType() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "tender.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                "dummy".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(UPLOAD_URL).file(file))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415))
                .andExpect(jsonPath("$.errorCode").value("UNSUPPORTED_FILE_TYPE"))
                .andExpect(jsonPath("$.path").value(UPLOAD_URL));
    }

    @Test
    void uploadInvalidSignatureAndExtensionSignatureMismatchReturnBadRequest() throws Exception {
        MockMultipartFile invalidPdf = new MockMultipartFile(
                "file", "spoofed.pdf", "application/pdf", "plain text".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile plainZipAsXlsx = new MockMultipartFile(
                "file",
                "fake.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                createPlainZipBytes());
        MockMultipartFile truncatedZipAsXlsx = new MockMultipartFile(
                "file",
                "truncated.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new byte[]{0x50, 0x4B, 0x03, 0x04, 0x00, 0x01});
        MockMultipartFile pdfAsXlsx = new MockMultipartFile(
                "file",
                "mismatch.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));

        for (MockMultipartFile invalid : new MockMultipartFile[]{
                invalidPdf, plainZipAsXlsx, truncatedZipAsXlsx, pdfAsXlsx}) {
            mockMvc.perform(multipart(UPLOAD_URL).file(invalid))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.errorCode").value("INVALID_FILE_SIGNATURE"))
                    .andExpect(jsonPath("$.path").value(UPLOAD_URL));
        }
    }

    @Test
    void uploadInvalidAndPathTraversalFilenamesReturnBadRequestWithoutLeakingPaths() throws Exception {
        byte[] pdf = "%PDF-1.7".getBytes(StandardCharsets.US_ASCII);
        MockMultipartFile blankName = new MockMultipartFile("file", "  ", "application/pdf", pdf);
        MockMultipartFile traversal = new MockMultipartFile("file", "../../etc/passwd.pdf", "application/pdf", pdf);

        mockMvc.perform(multipart(UPLOAD_URL).file(blankName))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILENAME"));

        mockMvc.perform(multipart(UPLOAD_URL).file(traversal))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILENAME"))
                .andExpect(content().string(not(containsString("passwd"))));
    }

    @Test
    void uploadExceedingConfiguredSizeReturnsPayloadTooLarge() throws Exception {
        byte[] oversized = new byte[2049];
        System.arraycopy("%PDF-".getBytes(StandardCharsets.US_ASCII), 0, oversized, 0, 5);
        MockMultipartFile file = new MockMultipartFile("file", "oversized.pdf", "application/pdf", oversized);

        mockMvc.perform(multipart(UPLOAD_URL).file(file))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.status").value(413))
                .andExpect(jsonPath("$.errorCode").value("FILE_TOO_LARGE"))
                .andExpect(jsonPath("$.path").value(UPLOAD_URL));
    }

    @Test
    void uploadMimeTypeMismatchReturnsBadRequest() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "tender.pdf", "text/plain", "%PDF-1.7".getBytes(StandardCharsets.US_ASCII));

        mockMvc.perform(multipart(UPLOAD_URL).file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("MIME_TYPE_MISMATCH"))
                .andExpect(jsonPath("$.path").value(UPLOAD_URL));
    }

    private byte[] createValidXlsxBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("<Types/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("xl/workbook.xml"));
            zip.write("<workbook/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return out.toByteArray();
    }

    private byte[] createPlainZipBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("not-excel.txt"));
            zip.write("hello".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return out.toByteArray();
    }

    private byte[] createOle2HeaderBytes() {
        return new byte[]{
                (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
                (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1,
                0x00, 0x00, 0x00, 0x00
        };
    }
}
