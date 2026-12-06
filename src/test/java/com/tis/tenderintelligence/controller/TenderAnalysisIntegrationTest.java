package com.tis.tenderintelligence.controller;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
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
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TenderAnalysisIntegrationTest {

    private static final String ANALYZE_URL = "/api/v1/tenders/analyze";
    private static final Path ISOLATED_TEMP_DIR;

    static {
        try {
            ISOLATED_TEMP_DIR = Files.createTempDirectory("tis-analyze-e2e-test-");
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
    void analyzeEndToEndDigitalPdfPreservesPrecisionProvenanceAndConditions() throws Exception {
        byte[] pdfBytes = createPdfBytes(
                new String[] {
                        "P-101: Centrifugal Pump",
                        "Flow rate: 150.00 m3/hr",
                        "Head: 45 m",
                        "Motor power: 007.50 kW",
                        "Operating temperature: 15-85 deg C"
                },
                new String[] {
                        "Section 2: Bid Security",
                        "Bidder must submit an EMD of INR 5,00,000 valid for 180 days.",
                        "Bid submission deadline: 2026-12-20 14:00 UTC.",
                        "Liquidated damages: 0.50% per week up to maximum 5.0%."
                });
        MockMultipartFile file = new MockMultipartFile(
                "file", "pump-tender-e2e.pdf", "application/pdf", pdfBytes);

        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.schemaVersion").value("provisional-1.0"))
                .andExpect(jsonPath("$.document.fileName").value("pump-tender-e2e.pdf"))
                .andExpect(jsonPath("$.document.format").value("PDF"))
                .andExpect(jsonPath("$.document.parsingStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.extractionSummary.pumpCount").value(1))
                .andExpect(jsonPath("$.pumpRequirements[0].pumpTag").value("P-101"))
                .andExpect(jsonPath("$.pumpRequirements[0].hydraulicParameters[?(@.parameterType=='FLOW_RATE')].numericValue")
                        .value(hasItem("150.00")))
                .andExpect(jsonPath("$.pumpRequirements[0].hydraulicParameters[?(@.parameterType=='FLOW_RATE')].source.pageNumber")
                        .value(hasItem(1)))
                .andExpect(jsonPath("$.pumpRequirements[0].motorParameters[?(@.parameterType=='MOTOR_POWER')].numericValue")
                        .value(hasItem("007.50")))
                .andExpect(jsonPath("$.pumpRequirements[0].operatingConditions[?(@.parameterType=='OPERATING_TEMPERATURE')].numericValue")
                        .value(hasItem("15-85")))
                .andExpect(jsonPath("$.biddingConditions[?(@.conditionType=='EMD')].extractedValue")
                        .value(hasItem("5,00,000")))
                .andExpect(jsonPath("$.biddingConditions[?(@.conditionType=='EMD')].source.pageNumber")
                        .value(hasItem(2)))
                .andExpect(jsonPath("$.biddingConditions[?(@.conditionType=='LIQUIDATED_DAMAGES')].extractedValue")
                        .value(hasItem("0.50")))
                .andExpect(jsonPath("$.biddingConditions[?(@.conditionType=='BID_SUBMISSION_DEADLINE')].extractedValue")
                        .value(hasItem("2026-12-20 14:00 UTC")));

        assertTempDirectoryClean();
    }

    @Test
    void analyzeEndToEndXlsxAndXlsPreserveSheetAndCellProvenance() throws Exception {
        MockMultipartFile xlsxFile = new MockMultipartFile(
                "file",
                "pump-commercial.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                createExcelBytes(true));

        mockMvc.perform(multipart(ANALYZE_URL).file(xlsxFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.document.format").value("XLSX"))
                .andExpect(jsonPath("$.document.parsingStatus").value("SUCCESS"))
                .andExpect(jsonPath("$.pumpRequirements[0].pumpTag").value("P-201"))
                .andExpect(jsonPath("$.pumpRequirements[0].hydraulicParameters[0].numericValue").value("120.50"))
                .andExpect(jsonPath("$.pumpRequirements[0].hydraulicParameters[0].source.sheetName").value("Pumps"))
                .andExpect(jsonPath("$.pumpRequirements[0].hydraulicParameters[0].source.rowNumber").value(2))
                .andExpect(jsonPath("$.pumpRequirements[0].hydraulicParameters[0].source.columnNumber").value(2))
                .andExpect(jsonPath("$.pumpRequirements[0].hydraulicParameters[0].source.cellReference").value("B2"))
                .andExpect(jsonPath("$.biddingConditions[0].conditionType").value("EMD"))
                .andExpect(jsonPath("$.biddingConditions[0].extractedValue").value("2,50,000.00"))
                .andExpect(jsonPath("$.biddingConditions[0].source.sheetName").value("Commercial"))
                .andExpect(jsonPath("$.biddingConditions[0].source.cellReference").value("B2"));

        MockMultipartFile xlsFile = new MockMultipartFile(
                "file", "pump-commercial.xls", "application/vnd.ms-excel", createExcelBytes(false));

        mockMvc.perform(multipart(ANALYZE_URL).file(xlsFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.document.format").value("XLS"))
                .andExpect(jsonPath("$.pumpRequirements[0].pumpTag").value("P-201"))
                .andExpect(jsonPath("$.biddingConditions[0].extractedValue").value("2,50,000.00"));

        assertTempDirectoryClean();
    }

    @Test
    void analyzeMixedPdfPreservesPartialSuccessAndHandlesEmptyValidPdf() throws Exception {
        byte[] mixedPdf = createPdfBytes(
                new String[] {
                        "P-301: Centrifugal Pump",
                        "Flow rate: 80 m3/hr",
                        "Tender validity: 90 days"
                },
                new String[0]);

        MockMultipartFile mixedFile = new MockMultipartFile(
                "file", "mixed.pdf", "application/pdf", mixedPdf);

        mockMvc.perform(multipart(ANALYZE_URL).file(mixedFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.document.parsingStatus").value("PARTIAL_SUCCESS"))
                .andExpect(jsonPath("$.pumpRequirements[0].pumpTag").value("P-301"))
                .andExpect(jsonPath("$.biddingConditions[0].conditionType").value("TENDER_VALIDITY"))
                .andExpect(jsonPath("$.warnings[0].sourceStage").value("DOCUMENT_PIPELINE"))
                .andExpect(jsonPath("$.warnings[0].message").value(containsString("OCR is unavailable")));

        byte[] irrelevantPdf = createPdfBytes(
                new String[] {"General cover letter thanking the recipient for their time."});
        MockMultipartFile irrelevantFile = new MockMultipartFile(
                "file", "cover.pdf", "application/pdf", irrelevantPdf);

        mockMvc.perform(multipart(ANALYZE_URL).file(irrelevantFile))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.extractionSummary.pumpCount").value(0))
                .andExpect(jsonPath("$.extractionSummary.biddingConditionCount").value(0))
                .andExpect(jsonPath("$.pumpRequirements").isEmpty())
                .andExpect(jsonPath("$.biddingConditions").isEmpty());

        assertTempDirectoryClean();
    }

    @Test
    void analyzeInvalidDocumentsFailCleanlyWithoutTempFileLeaks() throws Exception {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file", "empty.pdf", "application/pdf", new byte[0]);
        MockMultipartFile unsupportedFile = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not actually a pdf".getBytes(StandardCharsets.UTF_8));
        MockMultipartFile corruptPdf = new MockMultipartFile(
                "file", "corrupt.pdf", "application/pdf", "%PDF-1.7\nbroken content".getBytes(StandardCharsets.US_ASCII));

        mockMvc.perform(multipart(ANALYZE_URL).file(emptyFile))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("EMPTY_FILE"));

        mockMvc.perform(multipart(ANALYZE_URL).file(unsupportedFile))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode").value("UNSUPPORTED_FILE_TYPE"));

        mockMvc.perform(multipart(ANALYZE_URL).file(spoofedPdf))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILE_SIGNATURE"));

        mockMvc.perform(multipart(ANALYZE_URL).file(corruptPdf))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("CORRUPTED_DOCUMENT"));

        assertTempDirectoryClean();
    }

    private void assertTempDirectoryClean() throws IOException {
        if (Files.exists(ISOLATED_TEMP_DIR)) {
            try (var files = Files.list(ISOLATED_TEMP_DIR)) {
                assertThat(files.count()).isZero();
            }
        }
    }

    private byte[] createPdfBytes(String[]... pagesLines) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String[] lines : pagesLines) {
                PDPage page = new PDPage();
                doc.addPage(page);
                if (lines.length > 0) {
                    try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                        stream.beginText();
                        stream.setFont(font, 11);
                        stream.newLineAtOffset(50, 740);
                        for (String line : lines) {
                            stream.showText(line);
                            stream.newLineAtOffset(0, -16);
                        }
                        stream.endText();
                    }
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createExcelBytes(boolean xlsx) throws IOException {
        try (Workbook wb = xlsx ? new XSSFWorkbook() : new HSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet pumps = wb.createSheet("Pumps");
            Row header = pumps.createRow(0);
            header.createCell(0).setCellValue("P-201");
            Row flowRow = pumps.createRow(1);
            flowRow.createCell(0).setCellValue("Flow rate");
            flowRow.createCell(1).setCellValue("120.50 m3/h");

            Sheet commercial = wb.createSheet("Commercial");
            Row commHeader = commercial.createRow(0);
            commHeader.createCell(0).setCellValue("Commercial Terms");
            Row emdRow = commercial.createRow(1);
            emdRow.createCell(0).setCellValue("EMD Amount");
            emdRow.createCell(1).setCellValue("INR 2,50,000.00");

            wb.write(out);
            return out.toByteArray();
        }
    }
}
