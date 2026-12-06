package com.tis.tenderintelligence.qa;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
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
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EndToEndAndConcurrencyQaTest {

    private static final String ANALYZE_URL = "/api/v1/tenders/analyze";
    private static final Path ISOLATED_TEMP_DIR;

    static {
        try {
            ISOLATED_TEMP_DIR = Files.createTempDirectory("tis-qa-e2e-");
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

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void analyzeHandlesComplexMultiPumpPdfWithConflictsUnclassifiedConditionsAndNoStackTraceLeaks() throws Exception {
        byte[] pdfBytes = createPdfBytes(
                new String[] {
                        "P-101: Centrifugal Process Pump",
                        "Flow rate: 150.00 m3/hr",
                        "Head: 45 m",
                        "Casing: SS316L",
                        "Previous supply experience: 5 years mandatory",
                        "Section 2: Bid Security",
                        "Bidder must submit an EMD of INR 5,00,000 valid for 180 days."
                },
                new String[] {
                        "P-102: Booster Pump",
                        "Flow rate: 65.50 GPM",
                        "P-101 Flow rate: 180.00 m3/hr",
                        "Performance Bank Guarantee: 10% of contract price.",
                        "Bidder shall adhere to special local authority addendum clause."
                });

        MockMultipartFile file = new MockMultipartFile(
                "file", "UPPER-UNICODE-αβγ.PDF", "application/pdf", pdfBytes);

        MvcResult mvcResult = mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.schemaVersion").value("provisional-1.0"))
                .andExpect(jsonPath("$.document.fileName").value("UPPER-UNICODE-αβγ.PDF"))
                .andExpect(jsonPath("$.extractionSummary.pumpCount").value(2))
                .andReturn();

        JsonNode root = objectMapper.readTree(mvcResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertThat(root.path("extractionSummary").path("conflictCount").asInt()).isGreaterThanOrEqualTo(1);
        assertThat(root.path("extractionSummary").path("unresolvedConditionCount").asInt()).isEqualTo(1);
        assertThat(root.path("pumpRequirements").toString().toLowerCase())
                .doesNotContain("previous supply")
                .doesNotContain("bank guarantee");

        assertTempDirectoryClean();
    }

    @Test
    void analyzeMapsScannedPdfDocxSpoofCorruptedExcelMissingPartAndWrongMethodCorrectly() throws Exception {
        byte[] scannedPdf = createPdfBytes(new String[0]);
        byte[] docxSpoof = createDocxZipBytes();

        mockMvc.perform(multipart(ANALYZE_URL).file(
                        new MockMultipartFile("file", "scanned-only.pdf", "application/pdf", scannedPdf)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("OCR_ENGINE_UNAVAILABLE"))
                .andExpect(jsonPath("$.path").value(ANALYZE_URL));

        mockMvc.perform(multipart(ANALYZE_URL).file(
                        new MockMultipartFile("file", "spoof.xlsx",
                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", docxSpoof)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILE_SIGNATURE"));

        mockMvc.perform(multipart(ANALYZE_URL).file(
                        new MockMultipartFile("file", "broken.xls", "application/vnd.ms-excel",
                                new byte[] {
                                        (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0,
                                        (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1,
                                        0x00, 0x01, 0x02
                                })))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("CORRUPTED_DOCUMENT"));

        mockMvc.perform(multipart(ANALYZE_URL))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("MISSING_FILE"));

        MvcResult methodErr = mockMvc.perform(get(ANALYZE_URL))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.errorCode").value("METHOD_NOT_ALLOWED"))
                .andReturn();
        assertThat(methodErr.getResponse().getContentAsString()).doesNotContain("Exception").doesNotContain("com.tis");

        assertTempDirectoryClean();
    }

    @Test
    void concurrentDocumentUploadsExecuteIndependentlyWithoutDataLeakageOrTempFileLeaks() throws Exception {
        int workerCount = 8;
        ExecutorService pool = Executors.newFixedThreadPool(workerCount);
        CountDownLatch ready = new CountDownLatch(workerCount);
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<String>> tasks = new ArrayList<>();

        for (int i = 0; i < workerCount; i++) {
            final int idx = i;
            tasks.add(() -> {
                String tag = "P-" + (300 + idx);
                String flow = (110 + idx * 5) + ".25 m3/hr";
                String fileName;
                byte[] bytes;
                String mime;
                if (idx % 3 == 0) {
                    fileName = "concurrent-" + idx + ".pdf";
                    mime = "application/pdf";
                    bytes = createPdfBytes(new String[] {
                            tag + ": Vertical Pump",
                            "Flow rate: " + flow,
                            "EMD: INR " + (100_000 + idx * 1000)
                    });
                } else if (idx % 3 == 1) {
                    fileName = "concurrent-" + idx + ".xlsx";
                    mime = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                    bytes = createExcelBytes(true, tag, flow, "INR " + (200_000 + idx * 1000));
                } else {
                    fileName = "concurrent-" + idx + ".xls";
                    mime = "application/vnd.ms-excel";
                    bytes = createExcelBytes(false, tag, flow, "INR " + (300_000 + idx * 1000));
                }

                ready.countDown();
                start.await(5, TimeUnit.SECONDS);

                MvcResult res = mockMvc.perform(multipart(ANALYZE_URL)
                                .file(new MockMultipartFile("file", fileName, mime, bytes)))
                        .andExpect(status().isOk())
                        .andReturn();

                String body = res.getResponse().getContentAsString(StandardCharsets.UTF_8);
                JsonNode root = objectMapper.readTree(body);
                assertThat(root.path("document").path("fileName").asText()).isEqualTo(fileName);
                assertThat(root.path("pumpRequirements")).hasSize(1);
                assertThat(root.path("pumpRequirements").get(0).path("pumpTag").asText()).isEqualTo(tag);
                assertThat(root.path("pumpRequirements").get(0).path("hydraulicParameters").get(0).path("numericValue").asText())
                        .isEqualTo((110 + idx * 5) + ".25");
                return fileName;
            });
        }

        try {
            List<Future<String>> futures = new ArrayList<>();
            for (Callable<String> task : tasks) {
                futures.add(pool.submit(task));
            }
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            for (Future<String> future : futures) {
                assertThat(future.get(15, TimeUnit.SECONDS)).startsWith("concurrent-");
            }
        } finally {
            pool.shutdownNow();
        }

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

    private byte[] createExcelBytes(boolean xlsx, String tag, String flow, String emd) throws IOException {
        try (Workbook wb = xlsx ? new XSSFWorkbook() : new HSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet pumps = wb.createSheet("Pumps");
            pumps.createRow(0).createCell(0).setCellValue(tag);
            Row flowRow = pumps.createRow(1);
            flowRow.createCell(0).setCellValue("Flow rate");
            flowRow.createCell(1).setCellValue(flow);

            Sheet commercial = wb.createSheet("Commercial");
            Row emdRow = commercial.createRow(0);
            emdRow.createCell(0).setCellValue("EMD Amount");
            emdRow.createCell(1).setCellValue(emd);

            wb.write(out);
            return out.toByteArray();
        }
    }

    private byte[] createDocxZipBytes() throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream(); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("[Content_Types].xml"));
            zip.write("<Types></Types>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<w:document/>".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.finish();
            return out.toByteArray();
        }
    }
}
