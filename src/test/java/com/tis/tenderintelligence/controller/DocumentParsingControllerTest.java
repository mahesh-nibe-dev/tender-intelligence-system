package com.tis.tenderintelligence.controller;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentParsingControllerTest {

    private static final String PARSE_URL = "/api/v1/documents/parse";
    private static final Path ISOLATED_TEMP_DIR;

    static {
        try {
            ISOLATED_TEMP_DIR = Files.createTempDirectory("tis-parse-ctrl-test-");
        } catch (IOException ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("tis.parsing.temp-dir", ISOLATED_TEMP_DIR::toString);
        registry.add("tis.ocr.enabled", () -> "false");
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    void parseDigitalMultiPagePdfReturnsTextAndPageNumbersAndCleansTempFiles() throws Exception {
        byte[] pdfBytes = createDigitalPdfBytes(
                "Pump capacity: 100 m3/hr centrifugal pump",
                "Bid validity 90 days mandatory ISO 9001 certificate");
        MockMultipartFile file = new MockMultipartFile("file", "tender.pdf", "application/pdf", pdfBytes);

        mockMvc.perform(multipart(PARSE_URL).file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.documentName").value("tender.pdf"))
                .andExpect(jsonPath("$.documentFormat").value("PDF"))
                .andExpect(jsonPath("$.parsingStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.content[0].text").value(org.hamcrest.Matchers.containsString("100 m3/hr")))
                .andExpect(jsonPath("$.content[0].source.pageNumber").value(1))
                .andExpect(jsonPath("$.content[1].source.pageNumber").value(2));

        assertTempDirectoryClean();
    }

    @Test
    void parseXlsxAndXlsReturnSheetAndCellProvenance() throws Exception {
        byte[] xlsxBytes = createExcelBytes(true);
        MockMultipartFile xlsxFile = new MockMultipartFile(
                "file",
                "pump-schedule.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                xlsxBytes);

        mockMvc.perform(multipart(PARSE_URL).file(xlsxFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentFormat").value("XLSX"))
                .andExpect(jsonPath("$.parsingStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.content[0].text").value("Head"))
                .andExpect(jsonPath("$.content[0].source.sheetName").value("Specs"))
                .andExpect(jsonPath("$.content[0].source.rowNumber").value(1))
                .andExpect(jsonPath("$.content[0].source.columnNumber").value(1))
                .andExpect(jsonPath("$.content[0].source.cellReference").value("A1"))
                .andExpect(jsonPath("$.content[1].text").value("45"));

        byte[] xlsBytes = createExcelBytes(false);
        MockMultipartFile xlsFile = new MockMultipartFile(
                "file", "legacy.xls", "application/vnd.ms-excel", xlsBytes);

        mockMvc.perform(multipart(PARSE_URL).file(xlsFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentFormat").value("XLS"))
                .andExpect(jsonPath("$.parsingStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.content[1].text").value("45"));

        assertTempDirectoryClean();
    }

    @Test
    void parseCorruptedAndEncryptedPdfReturnUnprocessableEntityAndCleanTempFiles() throws Exception {
        MockMultipartFile corruptPdf = new MockMultipartFile(
                "file", "corrupt.pdf", "application/pdf", "%PDF-1.7\nbroken".getBytes(StandardCharsets.US_ASCII));
        MockMultipartFile encryptedPdf = new MockMultipartFile(
                "file", "locked.pdf", "application/pdf", createEncryptedPdfBytes());

        mockMvc.perform(multipart(PARSE_URL).file(corruptPdf))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.errorCode").value("CORRUPTED_DOCUMENT"));

        mockMvc.perform(multipart(PARSE_URL).file(encryptedPdf))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.errorCode").value("ENCRYPTED_DOCUMENT"));

        assertTempDirectoryClean();
    }

    @Test
    void parseScannedPdfWhenOcrDisabledReturnsServiceUnavailable() throws Exception {
        byte[] blankPdfBytes = createDigitalPdfBytes("");
        MockMultipartFile scannedPdf = new MockMultipartFile(
                "file", "scanned.pdf", "application/pdf", blankPdfBytes);

        mockMvc.perform(multipart(PARSE_URL).file(scannedPdf))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.errorCode").value("OCR_ENGINE_UNAVAILABLE"));

        assertTempDirectoryClean();
    }

    @Test
    void parseRejectsInvalidUploadUsingPhase4Validation() throws Exception {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);
        MockMultipartFile unsupported = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "text".getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart(PARSE_URL).file(empty))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("EMPTY_FILE"));

        mockMvc.perform(multipart(PARSE_URL).file(unsupported))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode").value("UNSUPPORTED_FILE_TYPE"));
    }

    private void assertTempDirectoryClean() throws IOException {
        try (var stream = Files.list(ISOLATED_TEMP_DIR)) {
            assertThat(stream.count()).isZero();
        }
    }

    private byte[] createDigitalPdfBytes(String... pageTexts) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String text : pageTexts) {
                PDPage page = new PDPage();
                document.addPage(page);
                if (text != null && !text.isEmpty()) {
                    try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                        stream.beginText();
                        stream.setFont(font, 12);
                        stream.newLineAtOffset(50, 700);
                        stream.showText(text);
                        stream.endText();
                    }
                }
            }
            document.save(out);
        }
        return out.toByteArray();
    }

    private byte[] createEncryptedPdfBytes() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (PDDocument document = new PDDocument()) {
            document.addPage(new PDPage());
            StandardProtectionPolicy policy =
                    new StandardProtectionPolicy("owner", "user", new AccessPermission());
            policy.setEncryptionKeyLength(128);
            document.protect(policy);
            document.save(out);
        }
        return out.toByteArray();
    }

    private byte[] createExcelBytes(boolean xlsx) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Workbook workbook = xlsx ? new XSSFWorkbook() : new HSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Specs");
            Row row = sheet.createRow(0);
            row.createCell(0).setCellValue("Head");
            row.createCell(1).setCellValue(45);
            workbook.write(out);
        }
        return out.toByteArray();
    }
}
