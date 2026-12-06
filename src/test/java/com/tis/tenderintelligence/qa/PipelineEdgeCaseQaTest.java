package com.tis.tenderintelligence.qa;

import com.tis.tenderintelligence.config.OcrProperties;
import com.tis.tenderintelligence.config.ParsingProperties;
import com.tis.tenderintelligence.config.UploadProperties;
import com.tis.tenderintelligence.exception.CorruptedDocumentException;
import com.tis.tenderintelligence.exception.InvalidFileException;
import com.tis.tenderintelligence.exception.OcrProcessingException;
import com.tis.tenderintelligence.exception.UnsupportedFileTypeException;
import com.tis.tenderintelligence.extractor.BiddingConditionExtractor;
import com.tis.tenderintelligence.extractor.PumpIdentifierExtractor;
import com.tis.tenderintelligence.extractor.PumpParameterExtractor;
import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionExtractionResult;
import com.tis.tenderintelligence.model.BiddingConditionType;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ExtractionStatus;
import com.tis.tenderintelligence.model.NormalizedDocument;
import com.tis.tenderintelligence.model.NormalizedTextBlock;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.PumpExtractionResult;
import com.tis.tenderintelligence.model.PumpParameterType;
import com.tis.tenderintelligence.model.PumpRequirement;
import com.tis.tenderintelligence.model.SourceLocation;
import com.tis.tenderintelligence.normalizer.UnitNormalizer;
import com.tis.tenderintelligence.normalizer.WhitespaceNormalizer;
import com.tis.tenderintelligence.parser.DocumentParserFactory;
import com.tis.tenderintelligence.parser.ExcelDocumentParser;
import com.tis.tenderintelligence.parser.PdfDocumentParser;
import com.tis.tenderintelligence.service.BiddingConditionExtractionService;
import com.tis.tenderintelligence.service.DocumentParsingService;
import com.tis.tenderintelligence.service.OcrService;
import com.tis.tenderintelligence.service.PumpRequirementExtractionService;
import com.tis.tenderintelligence.service.TextNormalizationService;
import com.tis.tenderintelligence.validation.FileTypeDetector;
import com.tis.tenderintelligence.validation.FileValidationService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PipelineEdgeCaseQaTest {

    @TempDir
    Path tempDir;

    private final WhitespaceNormalizer whitespaceNormalizer = new WhitespaceNormalizer();
    private final UnitNormalizer unitNormalizer = new UnitNormalizer();
    private final TextNormalizationService normalizationService =
            new TextNormalizationService(whitespaceNormalizer, unitNormalizer);
    private final PumpRequirementExtractionService pumpService =
            new PumpRequirementExtractionService(new PumpIdentifierExtractor(), new PumpParameterExtractor());
    private final BiddingConditionExtractionService biddingService =
            new BiddingConditionExtractionService(new BiddingConditionExtractor());
    private final ExcelDocumentParser excelParser = new ExcelDocumentParser();

    @Test
    void validationAcceptsUppercaseAndUnicodeFilenamesAndRejectsDocxSpoofAndTraversal() throws Exception {
        UploadProperties uploadProps = new UploadProperties(10_485_760L, List.of("pdf", "xlsx", "xls"));
        FileValidationService validationService = new FileValidationService(uploadProps, new FileTypeDetector());

        byte[] pdfBytes = createDigitalPdf("Page 1 technical specification");
        byte[] xlsxBytes = createSimpleXlsxBytes();
        byte[] docxBytes = createDocxZipBytes();

        assertThat(validationService.validate(
                new MockMultipartFile("file", "TENDER-UPPER.PDF", "application/pdf", pdfBytes)).format())
                .isEqualTo(DocumentFormat.PDF);
        assertThat(validationService.validate(
                new MockMultipartFile("file", "pompe-αβγ.xlsx",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", xlsxBytes)).format())
                .isEqualTo(DocumentFormat.XLSX);

        assertThatThrownBy(() -> validationService.validate(
                new MockMultipartFile("file", "..\\..\\evil.pdf", "application/pdf", pdfBytes)))
                .isInstanceOf(InvalidFileException.class);
        assertThatThrownBy(() -> validationService.validate(
                new MockMultipartFile("file", "evil\0.pdf", "application/pdf", pdfBytes)))
                .isInstanceOf(InvalidFileException.class);
        assertThatThrownBy(() -> validationService.validate(
                new MockMultipartFile("file", "word-renamed.xlsx",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", docxBytes)))
                .isInstanceOf(InvalidFileException.class);
        assertThatThrownBy(() -> validationService.validate(
                new MockMultipartFile("file", "tender.doc", "application/msword", new byte[] {1, 2, 3, 4})))
                .isInstanceOf(UnsupportedFileTypeException.class);
    }

    @Test
    void excelParserHandlesZeroSheetWorkbookSparseBlankRowsUnusualSheetNamesAndLargeSheet() throws Exception {
        Path zeroSheet = tempDir.resolve("empty-workbook.xlsx");
        try (Workbook wb = new XSSFWorkbook(); var out = Files.newOutputStream(zeroSheet)) {
            wb.write(out);
        }
        ParsedDocument zeroResult = excelParser.parse(zeroSheet, "empty-workbook.xlsx");
        assertThat(zeroResult.parsingStatus()).isEqualTo(ParsingStatus.SUCCESS);
        assertThat(zeroResult.sheets()).isEmpty();
        assertThat(zeroResult.content()).isEmpty();

        Path mixed = tempDir.resolve("qa-edge.xlsx");
        try (Workbook wb = new XSSFWorkbook()) {
            Sheet emptySheet = wb.createSheet("Blank Sheet");
            emptySheet.createRow(0).createCell(0).setBlank();

            Sheet unusual = wb.createSheet("Pump & Bid (v1)!");
            Row r0 = unusual.createRow(2);
            r0.createCell(3).setCellValue("P-101");
            Row r1 = unusual.createRow(5);
            Cell formulaErr = r1.createCell(0);
            formulaErr.setCellFormula("1/0");

            Sheet large = wb.createSheet("Large Schedule");
            for (int i = 0; i < 400; i++) {
                Row row = large.createRow(i);
                row.createCell(0).setCellValue("Item " + i);
                row.createCell(1).setCellValue(i + 1.25);
            }

            try (var out = Files.newOutputStream(mixed)) {
                wb.write(out);
            }
        }

        ParsedDocument mixedResult = excelParser.parse(mixed, "qa-edge.xlsx");
        assertThat(mixedResult.parsingStatus()).isEqualTo(ParsingStatus.SUCCESS);
        assertThat(mixedResult.content()).anyMatch(block ->
                "Pump & Bid (v1)!".equals(block.source().sheetName())
                        && "P-101".equals(block.text())
                        && block.source().rowNumber() == 3
                        && "D3".equals(block.source().cellReference()));
        assertThat(mixedResult.content().stream()
                .filter(b -> "Large Schedule".equals(b.source().sheetName()))
                .count()).isEqualTo(800L);
    }

    @Test
    void ocrTimeoutDuringParsingPropagatesCleanlyAndDeletesStagedTempFile() throws Exception {
        Path isolatedTemp = tempDir.resolve("ocr-timeout-staging");
        ParsingProperties parsingProps = new ParsingProperties(isolatedTemp.toString(), 20, 1_048_576L, 20);
        OcrProperties ocrProps = new OcrProperties(true, "tesseract", "", "eng", 150, 4000, 4000, 5);
        UploadProperties uploadProps = new UploadProperties(10_485_760L, List.of("pdf", "xlsx", "xls"));

        OcrService timeoutOcr = mock(OcrService.class);
        when(timeoutOcr.isAvailable()).thenReturn(true);
        when(timeoutOcr.recognizeText(any())).thenThrow(new OcrProcessingException("OCR engine timed out after 5s"));

        PdfDocumentParser pdfParser = new PdfDocumentParser(parsingProps, ocrProps, timeoutOcr);
        DocumentParsingService parsingService = new DocumentParsingService(
                new FileValidationService(uploadProps, new FileTypeDetector()),
                new DocumentParserFactory(List.of(pdfParser, excelParser)),
                parsingProps);

        byte[] scannedLikePdf = createBlankPdfBytes();
        MockMultipartFile file = new MockMultipartFile("file", "scanned-timeout.pdf", "application/pdf", scannedLikePdf);

        assertThatThrownBy(() -> parsingService.parseToParsedDocument(file))
                .isInstanceOf(OcrProcessingException.class)
                .hasMessageContaining("timed out");

        try (var remaining = Files.list(isolatedTemp)) {
            assertThat(remaining.count()).isZero();
        }
    }

    @Test
    void normalizationPreservesSubscriptsSuperscriptsNegativesLeadingZerosIndianCommasAndIsIdempotent() {
        String raw = "P-101: CO\u2082 / H\u2082O   pump\tFlow: 150.00 M3/Hr\nPower: 007.50 KW\nTemp: -15.5 Deg C to 85 deg c\nEMD: INR 5,00,000\nRatio: 15-85";
        ParsedDocument parsed = new ParsedDocument(
                "norm-qa.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(),
                List.of(),
                List.of(new ParsedTextBlock(raw, SourceLocation.forPdfPage(1))),
                List.of()
        );

        NormalizedDocument first = normalizationService.normalize(parsed);
        String normalizedText = first.content().get(0).normalizedText();

        assertThat(normalizedText)
                .contains("CO\u2082")
                .contains("H\u2082O")
                .contains("150.00 m\u00B3/h")
                .contains("007.50 kW")
                .contains("-15.5 \u00B0C")
                .contains("85 \u00B0C")
                .contains("5,00,000")
                .contains("15-85");

        String secondPass = unitNormalizer.normalize(whitespaceNormalizer.normalize(normalizedText));
        assertThat(secondPass).isEqualTo(normalizedText);
    }

    @Test
    void pumpExtractionDoesNotLeakCommercialClausesIntoPumpParameters() {
        String clauseText = "P-101: Centrifugal Pump\n"
                + "Flow rate: 100 m³/h\n"
                + "Power supply: 415V/50Hz\n"
                + "Performance Bank Guarantee: 10% of contract price\n"
                + "Delivery period: 12 weeks from PO\n"
                + "Warranty period: 24 months from commissioning\n"
                + "Retention money: 5% for defect liability\n"
                + "Previous supply experience: 5 years mandatory\n"
                + "Payment terms: 30 days net\n"
                + "GST Registration: Mandatory\n"
                + "Flow rate: TBD";
        NormalizedDocument doc = new NormalizedDocument(
                "mixed-clauses.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(new NormalizedTextBlock(
                        clauseText,
                        clauseText,
                        SourceLocation.forPdfPage(1),
                        false)),
                List.of()
        );

        PumpExtractionResult pumpResult = pumpService.extract(doc);
        assertThat(pumpResult.pumps()).hasSize(1);
        PumpRequirement pump = pumpResult.pumps().get(0);

        List<String> allExtractedNamesAndRaw = new java.util.ArrayList<>();
        pump.hydraulicParameters().forEach(p -> allExtractedNamesAndRaw.add(p.parameterName() + ":" + p.rawValue()));
        pump.motorParameters().forEach(p -> allExtractedNamesAndRaw.add(p.parameterName() + ":" + p.rawValue()));
        pump.materialSpecifications().forEach(p -> allExtractedNamesAndRaw.add(p.parameterName() + ":" + p.rawValue()));
        pump.operatingConditions().forEach(p -> allExtractedNamesAndRaw.add(p.parameterName() + ":" + p.rawValue()));
        pump.additionalRequirements().forEach(p -> allExtractedNamesAndRaw.add(p.parameterName() + ":" + p.rawValue()));

        assertThat(allExtractedNamesAndRaw)
                .noneMatch(s -> s.toLowerCase().contains("warranty"))
                .noneMatch(s -> s.toLowerCase().contains("guarantee"))
                .noneMatch(s -> s.toLowerCase().contains("delivery"))
                .noneMatch(s -> s.toLowerCase().contains("retention"))
                .noneMatch(s -> s.toLowerCase().contains("previous supply"))
                .noneMatch(s -> s.toLowerCase().contains("payment"))
                .noneMatch(s -> s.toLowerCase().contains("gst"));

        assertThat(pump.hydraulicParameters())
                .anyMatch(p -> p.parameterType() == PumpParameterType.FLOW_RATE
                        && "100".equals(p.numericValue())
                        && p.status() == ExtractionStatus.EXTRACTED);
    }

    @Test
    void multiLotMultiValuedBiddingConditionsKeepDistinctLotScopesWithoutFalseDeduplication() {
        NormalizedDocument doc = new NormalizedDocument(
                "multi-lot-inspection.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(
                        new NormalizedTextBlock(
                                "Lot 1: Third-party inspection required prior to dispatch.",
                                "Lot 1: Third-party inspection required prior to dispatch.",
                                SourceLocation.forPdfPage(1),
                                false),
                        new NormalizedTextBlock(
                                "Lot 2: Third-party inspection required prior to dispatch.",
                                "Lot 2: Third-party inspection required prior to dispatch.",
                                SourceLocation.forPdfPage(2),
                                false)
                ),
                List.of()
        );

        BiddingConditionExtractionResult result = biddingService.extract(doc);
        List<BiddingCondition> inspections = result.conditions().stream()
                .filter(c -> c.conditionType() == BiddingConditionType.INSPECTION_TESTING)
                .toList();

        assertThat(inspections).hasSize(2);
        assertThat(inspections).extracting(c -> c.source().pageNumber()).containsExactly(1, 2);
    }

    @Test
    void corruptedWorkbookThrowsCorruptedDocumentException() throws Exception {
        Path corrupt = tempDir.resolve("bad.xlsx");
        Files.write(corrupt, "not a workbook".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> excelParser.parse(corrupt, "bad.xlsx"))
                .isInstanceOf(CorruptedDocumentException.class);
    }

    private byte[] createDigitalPdf(String text) throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                stream.newLineAtOffset(50, 740);
                stream.showText(text);
                stream.endText();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createBlankPdfBytes() throws IOException {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            doc.addPage(new PDPage());
            doc.save(out);
            return out.toByteArray();
        }
    }

    private byte[] createSimpleXlsxBytes() throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            wb.createSheet("Sheet1").createRow(0).createCell(0).setCellValue("Sample");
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
