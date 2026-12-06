package com.tis.tenderintelligence.parser;

import com.tis.tenderintelligence.config.OcrProperties;
import com.tis.tenderintelligence.config.ParsingProperties;
import com.tis.tenderintelligence.exception.UnsupportedFileTypeException;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.service.OcrService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DocumentParserFactoryTest {

    private final PdfDocumentParser pdfParser = new PdfDocumentParser(
            new ParsingProperties("", 100, 2_097_152L, 20),
            new OcrProperties(true, "tesseract", "", "eng", 200, 4000, 4000, 30),
            Mockito.mock(OcrService.class));
    private final ExcelDocumentParser excelParser = new ExcelDocumentParser();
    private final DocumentParserFactory factory = new DocumentParserFactory(List.of(pdfParser, excelParser));

    @Test
    void selectsMatchingParserForAllSupportedFormats() {
        assertThat(factory.getParser(DocumentFormat.PDF)).isSameAs(pdfParser);
        assertThat(factory.getParser(DocumentFormat.XLSX)).isSameAs(excelParser);
        assertThat(factory.getParser(DocumentFormat.XLS)).isSameAs(excelParser);
    }

    @Test
    void throwsUnsupportedWhenFormatNullOrUnregistered() {
        DocumentParserFactory emptyFactory = new DocumentParserFactory(List.of());

        assertThatThrownBy(() -> factory.getParser(null))
                .isInstanceOf(UnsupportedFileTypeException.class);
        assertThatThrownBy(() -> emptyFactory.getParser(DocumentFormat.PDF))
                .isInstanceOf(UnsupportedFileTypeException.class);
    }
}
