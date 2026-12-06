package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.config.OcrProperties;
import com.tis.tenderintelligence.config.ParsingProperties;
import com.tis.tenderintelligence.exception.OcrProcessingException;
import com.tis.tenderintelligence.exception.OcrUnavailableException;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TesseractCliOcrServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void returnsUnavailableWhenDisabledOrExecutableMissing() {
        ParsingProperties parsingProps = new ParsingProperties(tempDir.toString(), 50, 1_048_576L, 20);
        OcrProperties disabledProps = new OcrProperties(false, "tesseract", "", "eng", 200, 4000, 4000, 30);
        OcrProperties missingBinProps = new OcrProperties(
                true, tempDir.resolve("nonexistent-tesseract-bin").toString(), "", "eng", 200, 4000, 4000, 30);

        TesseractCliOcrService disabledService = new TesseractCliOcrService(disabledProps, parsingProps);
        TesseractCliOcrService missingBinService = new TesseractCliOcrService(missingBinProps, parsingProps);

        assertThat(disabledService.isAvailable()).isFalse();
        assertThat(missingBinService.isAvailable()).isFalse();
    }

    @Test
    void throwsOcrUnavailableExceptionWhenRecognizeTextCalledWithoutTesseract() {
        ParsingProperties parsingProps = new ParsingProperties(tempDir.toString(), 50, 1_048_576L, 20);
        OcrProperties missingBinProps = new OcrProperties(
                true, tempDir.resolve("nonexistent-tesseract-bin").toString(), "", "eng", 200, 4000, 4000, 30);
        TesseractCliOcrService service = new TesseractCliOcrService(missingBinProps, parsingProps);

        BufferedImage validImage = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);

        assertThatThrownBy(() -> service.recognizeText(validImage))
                .isInstanceOf(OcrUnavailableException.class);
    }

    @Test
    void rejectsNullOrOversizedRenderedImagesBeforeProcessLaunch() {
        ParsingProperties parsingProps = new ParsingProperties(tempDir.toString(), 50, 1_048_576L, 20);
        OcrProperties tightBounds = new OcrProperties(true, "tesseract", "", "eng", 200, 500, 500, 30);
        TesseractCliOcrService service = new TesseractCliOcrService(tightBounds, parsingProps);

        BufferedImage oversized = new BufferedImage(600, 200, BufferedImage.TYPE_INT_RGB);

        assertThatThrownBy(() -> service.recognizeText(null))
                .isInstanceOf(OcrProcessingException.class);
        assertThatThrownBy(() -> service.recognizeText(oversized))
                .isInstanceOf(OcrProcessingException.class)
                .hasMessageContaining("maximum allowed OCR dimensions");
    }
}
