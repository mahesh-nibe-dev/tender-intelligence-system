package com.tis.tenderintelligence.parser;

import com.tis.tenderintelligence.config.OcrProperties;
import com.tis.tenderintelligence.config.ParsingProperties;
import com.tis.tenderintelligence.exception.CorruptedDocumentException;
import com.tis.tenderintelligence.exception.DocumentParsingException;
import com.tis.tenderintelligence.exception.EncryptedDocumentException;
import com.tis.tenderintelligence.exception.OcrUnavailableException;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsedPage;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.SourceLocation;
import com.tis.tenderintelligence.service.OcrService;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

@Component
public class PdfDocumentParser implements DocumentParser {

    private static final float POINTS_PER_INCH = 72.0f;

    private final ParsingProperties parsingProperties;
    private final OcrProperties ocrProperties;
    private final OcrService ocrService;

    public PdfDocumentParser(
            ParsingProperties parsingProperties,
            OcrProperties ocrProperties,
            OcrService ocrService) {
        this.parsingProperties = parsingProperties;
        this.ocrProperties = ocrProperties;
        this.ocrService = ocrService;
    }

    @Override
    public boolean supports(DocumentFormat format) {
        return format == DocumentFormat.PDF;
    }

    @Override
    public ParsedDocument parse(Path documentPath, String originalFilename) {
        MemoryUsageSetting memorySetting =
                MemoryUsageSetting.setupMixed(parsingProperties.pdfInMemoryThresholdBytes());

        try (PDDocument document = Loader.loadPDF(documentPath.toFile(), memorySetting.streamCache)) {
            int totalPages = document.getNumberOfPages();
            if (totalPages == 0) {
                throw new CorruptedDocumentException("PDF document contains no pages");
            }
            if (totalPages > parsingProperties.maxPdfPages()) {
                throw new DocumentParsingException(
                        "PDF page count (" + totalPages + ") exceeds maximum allowed limit of "
                                + parsingProperties.maxPdfPages());
            }

            return extractPages(document, originalFilename, totalPages);
        } catch (InvalidPasswordException ex) {
            throw new EncryptedDocumentException("Encrypted or password-protected PDF documents are not supported", ex);
        } catch (EncryptedDocumentException | DocumentParsingException | CorruptedDocumentException
                 | OcrUnavailableException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new CorruptedDocumentException("Failed to read PDF document; file may be corrupted", ex);
        }
    }

    private ParsedDocument extractPages(PDDocument document, String originalFilename, int totalPages)
            throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        PDFRenderer renderer = new PDFRenderer(document);

        List<ParsedPage> pages = new ArrayList<>();
        List<ParsedTextBlock> allBlocks = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        boolean ocrUnavailableForAnyPage = false;

        for (int pageNum = 1; pageNum <= totalPages; pageNum++) {
            stripper.setStartPage(pageNum);
            stripper.setEndPage(pageNum);
            String extracted = stripper.getText(document);
            String trimmed = extracted == null ? "" : extracted.trim();

            if (trimmed.length() >= parsingProperties.minTextCharsPerPage()) {
                ParsedTextBlock block = new ParsedTextBlock(trimmed, SourceLocation.forPdfPage(pageNum));
                pages.add(new ParsedPage(pageNum, false, List.of(block)));
                allBlocks.add(block);
                continue;
            }

            if (!ocrService.isAvailable()) {
                ocrUnavailableForAnyPage = true;
                warnings.add("Page " + pageNum + " contains no meaningful extractable text and OCR is unavailable");
                pages.add(new ParsedPage(pageNum, false, List.of()));
                continue;
            }

            String ocrText = renderAndRecognizePage(document, renderer, pageNum, warnings);
            if (!ocrText.isEmpty()) {
                ParsedTextBlock block = new ParsedTextBlock(ocrText, SourceLocation.forPdfPage(pageNum));
                pages.add(new ParsedPage(pageNum, true, List.of(block)));
                allBlocks.add(block);
            } else {
                pages.add(new ParsedPage(pageNum, true, List.of()));
                warnings.add("OCR produced no text for page " + pageNum);
            }
        }

        if (ocrUnavailableForAnyPage && allBlocks.isEmpty()) {
            throw new OcrUnavailableException(
                    "Scanned or empty-text PDF requires OCR, but Tesseract OCR is not available");
        }

        ParsingStatus status = warnings.isEmpty() ? ParsingStatus.SUCCESS : ParsingStatus.PARTIAL_SUCCESS;
        return new ParsedDocument(
                originalFilename,
                DocumentFormat.PDF,
                status,
                List.copyOf(pages),
                List.of(),
                List.copyOf(allBlocks),
                List.copyOf(warnings)
        );
    }

    private String renderAndRecognizePage(
            PDDocument document, PDFRenderer renderer, int pageNum, List<String> warnings) throws IOException {
        PDPage page = document.getPage(pageNum - 1);
        float effectiveDpi = computeSafeDpi(page, pageNum, warnings);
        BufferedImage image = null;
        try {
            image = renderer.renderImageWithDPI(pageNum - 1, effectiveDpi, ImageType.RGB);
            String recognized = ocrService.recognizeText(image);
            return recognized == null ? "" : recognized.trim();
        } finally {
            if (image != null) {
                image.flush();
            }
        }
    }

    private float computeSafeDpi(PDPage page, int pageNum, List<String> warnings) {
        float requestedDpi = ocrProperties.dpi();
        PDRectangle box = page.getCropBox();
        if (box == null || box.getWidth() <= 0 || box.getHeight() <= 0) {
            return requestedDpi;
        }
        float maxDpiByWidth = (ocrProperties.maxImageWidth() * POINTS_PER_INCH) / box.getWidth();
        float maxDpiByHeight = (ocrProperties.maxImageHeight() * POINTS_PER_INCH) / box.getHeight();
        float safeMaxDpi = Math.min(maxDpiByWidth, maxDpiByHeight);
        if (safeMaxDpi < requestedDpi) {
            warnings.add("Reduced OCR DPI on page " + pageNum + " to respect maximum rendered image bounds");
            return Math.max(72.0f, safeMaxDpi);
        }
        return requestedDpi;
    }
}
