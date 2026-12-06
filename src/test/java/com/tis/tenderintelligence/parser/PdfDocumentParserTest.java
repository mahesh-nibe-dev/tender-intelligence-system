package com.tis.tenderintelligence.parser;

import com.tis.tenderintelligence.config.OcrProperties;
import com.tis.tenderintelligence.config.ParsingProperties;
import com.tis.tenderintelligence.exception.CorruptedDocumentException;
import com.tis.tenderintelligence.exception.DocumentParsingException;
import com.tis.tenderintelligence.exception.EncryptedDocumentException;
import com.tis.tenderintelligence.exception.OcrProcessingException;
import com.tis.tenderintelligence.exception.OcrUnavailableException;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.service.OcrService;
import java.awt.image.BufferedImage;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PdfDocumentParserTest {

    @TempDir
    Path tempDir;

    @Mock
    private OcrService ocrService;

    private ParsingProperties parsingProperties;
    private OcrProperties ocrProperties;
    private PdfDocumentParser parser;

    @BeforeEach
    void setUp() {
        parsingProperties = new ParsingProperties(tempDir.toString(), 50, 2_097_152L, 20);
        ocrProperties = new OcrProperties(true, "tesseract", "", "eng", 150, 4000, 4000, 30);
        parser = new PdfDocumentParser(parsingProperties, ocrProperties, ocrService);
    }

    @Test
    void extractsMultiPageDigitalPdfWithPageBoundariesAndNoOcrInvocation() throws IOException {
        Path pdf = createTextPdf("multi-page.pdf",
                "Pump Tag P-101 Centrifugal Pump Flow 150 m3/h",
                "Submission deadline 2026-12-20 ISO 9001 required",
                "Material SS316 casing and Bronze impeller");

        ParsedDocument result = parser.parse(pdf, "tender.pdf");

        assertThat(result.documentName()).isEqualTo("tender.pdf");
        assertThat(result.documentFormat()).isEqualTo(DocumentFormat.PDF);
        assertThat(result.parsingStatus()).isEqualTo(ParsingStatus.SUCCESS);
        assertThat(result.pages()).hasSize(3);
        assertThat(result.content()).hasSize(3);
        assertThat(result.content().get(0).text()).contains("P-101");
        assertThat(result.content().get(0).source().pageNumber()).isEqualTo(1);
        assertThat(result.content().get(1).text()).contains("ISO 9001");
        assertThat(result.content().get(1).source().pageNumber()).isEqualTo(2);
        assertThat(result.content().get(2).text()).contains("SS316");
        assertThat(result.content().get(2).source().pageNumber()).isEqualTo(3);
        assertThat(result.warnings()).isEmpty();
        verifyNoInteractions(ocrService);
    }

    @Test
    void throwsOcrUnavailableWhenScannedPdfDetectedAndOcrUnavailable() throws IOException {
        Path blankPdf = createTextPdf("scanned.pdf", "");
        when(ocrService.isAvailable()).thenReturn(false);

        assertThatThrownBy(() -> parser.parse(blankPdf, "scanned.pdf"))
                .isInstanceOf(OcrUnavailableException.class);
    }

    @Test
    void returnsPartialSuccessWithWarningOnMixedPdfWhenOcrUnavailable() throws IOException {
        Path mixedPdf = createTextPdf("mixed.pdf",
                "Commercial conditions require bid bond of 2 percent.",
                "");
        when(ocrService.isAvailable()).thenReturn(false);

        ParsedDocument result = parser.parse(mixedPdf, "mixed.pdf");

        assertThat(result.parsingStatus()).isEqualTo(ParsingStatus.PARTIAL_SUCCESS);
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).source().pageNumber()).isEqualTo(1);
        assertThat(result.warnings()).hasSize(1);
        assertThat(result.warnings().get(0)).contains("Page 2").contains("OCR is unavailable");
    }

    @Test
    void parsesScannedPdfPageUsingMockedOcrServicePreservingPageNumber() throws IOException {
        Path scannedPdf = createTextPdf("scanned-mock.pdf", "");
        when(ocrService.isAvailable()).thenReturn(true);
        when(ocrService.recognizeText(any(BufferedImage.class)))
                .thenReturn("Pump capacity: 100 m3/hr");

        ParsedDocument result = parser.parse(scannedPdf, "scanned-mock.pdf");

        assertThat(result.parsingStatus()).isEqualTo(ParsingStatus.SUCCESS);
        assertThat(result.pages()).hasSize(1);
        assertThat(result.pages().get(0).ocrApplied()).isTrue();
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).text()).isEqualTo("Pump capacity: 100 m3/hr");
        assertThat(result.content().get(0).source().pageNumber()).isEqualTo(1);
        verify(ocrService).recognizeText(any(BufferedImage.class));
    }

    @Test
    void propagatesOcrProcessingFailure() throws IOException {
        Path scannedPdf = createTextPdf("ocr-error.pdf", "");
        when(ocrService.isAvailable()).thenReturn(true);
        when(ocrService.recognizeText(any(BufferedImage.class)))
                .thenThrow(new OcrProcessingException("Tesseract OCR timed out"));

        assertThatThrownBy(() -> parser.parse(scannedPdf, "ocr-error.pdf"))
                .isInstanceOf(OcrProcessingException.class);
    }

    @Test
    void rejectsPdfExceedingConfiguredMaxPages() throws IOException {
        ParsingProperties strictLimit = new ParsingProperties(tempDir.toString(), 2, 2_097_152L, 20);
        PdfDocumentParser strictParser = new PdfDocumentParser(strictLimit, ocrProperties, ocrService);
        Path threePagePdf = createTextPdf("too-many-pages.pdf",
                "Page one text content here",
                "Page two text content here",
                "Page three text content here");

        assertThatThrownBy(() -> strictParser.parse(threePagePdf, "too-many-pages.pdf"))
                .isInstanceOf(DocumentParsingException.class)
                .hasMessageContaining("exceeds maximum allowed limit");
    }

    @Test
    void rejectsCorruptedAndEncryptedPdfs() throws IOException {
        Path corruptPdf = tempDir.resolve("corrupt.pdf");
        Files.writeString(corruptPdf, "%PDF-1.7\nnot a valid xref body", StandardCharsets.US_ASCII);

        Path encryptedPdf = createEncryptedPdf("encrypted.pdf");

        assertThatThrownBy(() -> parser.parse(corruptPdf, "corrupt.pdf"))
                .isInstanceOf(CorruptedDocumentException.class);

        assertThatThrownBy(() -> parser.parse(encryptedPdf, "encrypted.pdf"))
                .isInstanceOf(EncryptedDocumentException.class);
    }

    private Path createTextPdf(String filename, String... pageTexts) throws IOException {
        Path target = tempDir.resolve(filename);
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
            document.save(target.toFile());
        }
        return target;
    }

    private Path createEncryptedPdf(String filename) throws IOException {
        Path target = tempDir.resolve(filename);
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage();
            document.addPage(page);
            AccessPermission permissions = new AccessPermission();
            StandardProtectionPolicy policy = new StandardProtectionPolicy("owner-secret", "user-secret", permissions);
            policy.setEncryptionKeyLength(128);
            document.protect(policy);
            document.save(target.toFile());
        }
        return target;
    }
}
