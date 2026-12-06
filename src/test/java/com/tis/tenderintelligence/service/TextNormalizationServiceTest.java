package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.NormalizedDocument;
import com.tis.tenderintelligence.model.NormalizedTextBlock;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsedPage;
import com.tis.tenderintelligence.model.ParsedSheet;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.SourceLocation;
import com.tis.tenderintelligence.normalizer.UnitNormalizer;
import com.tis.tenderintelligence.normalizer.WhitespaceNormalizer;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextNormalizationServiceTest {

    private final TextNormalizationService service =
            new TextNormalizationService(new WhitespaceNormalizer(), new UnitNormalizer());

    @Test
    void rejectsNullParsedDocument() {
        assertThatThrownBy(() -> service.normalize(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be null");
    }

    @Test
    void normalizesMultiPageMixedPdfPreservingOriginAndSourceLocationsWithoutMerging() {
        ParsedTextBlock page1Block = new ParsedTextBlock(
                "  Pump\tP-101 :  150  gpm ,  37 KW  ",
                SourceLocation.forPdfPage(1));
        ParsedTextBlock page2Block = new ParsedTextBlock(
                "Operating\u00A0Temp : 15-85\u200B Deg C\r\n\r\n\r\n16 BAR, 2900 RPM",
                SourceLocation.forPdfPage(2));

        ParsedDocument parsed = new ParsedDocument(
                "mixed-tender.pdf",
                DocumentFormat.PDF,
                ParsingStatus.PARTIAL_SUCCESS,
                List.of(
                        new ParsedPage(1, false, List.of(page1Block)),
                        new ParsedPage(2, true, List.of(page2Block))
                ),
                List.of(),
                List.of(page1Block, page2Block),
                List.of("Sample warning")
        );

        NormalizedDocument normalized = service.normalize(parsed);

        assertThat(normalized.documentName()).isEqualTo("mixed-tender.pdf");
        assertThat(normalized.documentFormat()).isEqualTo(DocumentFormat.PDF);
        assertThat(normalized.parsingStatus()).isEqualTo(ParsingStatus.PARTIAL_SUCCESS);
        assertThat(normalized.warnings()).containsExactly("Sample warning");
        assertThat(normalized.content()).hasSize(2);

        NormalizedTextBlock first = normalized.content().get(0);
        assertThat(first.originalText()).isEqualTo("  Pump\tP-101 :  150  gpm ,  37 KW  ");
        assertThat(first.normalizedText()).isEqualTo("Pump P-101: 150 GPM, 37 kW");
        assertThat(first.source()).isEqualTo(SourceLocation.forPdfPage(1));
        assertThat(first.ocrApplied()).isFalse();

        NormalizedTextBlock second = normalized.content().get(1);
        assertThat(second.normalizedText()).isEqualTo("Operating Temp: 15-85 °C\n\n16 bar, 2900 rpm");
        assertThat(second.source()).isEqualTo(SourceLocation.forPdfPage(2));
        assertThat(second.ocrApplied()).isTrue();

        // Original ParsedDocument remains unaltered
        assertThat(parsed.content().get(0).text()).isEqualTo("  Pump\tP-101 :  150  gpm ,  37 KW  ");
    }

    @Test
    void normalizesMultiSheetExcelPreservingRowColumnAndCellReferencesSeparately() {
        ParsedTextBlock cellA1 = new ParsedTextBlock(
                "Flow  Rate", SourceLocation.forExcelCell("PumpSpecs", 1, 1, "A1"));
        ParsedTextBlock cellB1 = new ParsedTextBlock(
                " 100.50 M3/Hr ", SourceLocation.forExcelCell("PumpSpecs", 1, 2, "B1"));
        ParsedTextBlock cellA2 = new ParsedTextBlock(
                "007.50\tK.W.", SourceLocation.forExcelCell("Commercial", 4, 1, "A4"));

        ParsedDocument parsed = new ParsedDocument(
                "schedule.xlsx",
                DocumentFormat.XLSX,
                ParsingStatus.SUCCESS,
                List.of(),
                List.of(
                        new ParsedSheet("PumpSpecs", List.of(cellA1, cellB1)),
                        new ParsedSheet("Commercial", List.of(cellA2))
                ),
                List.of(cellA1, cellB1, cellA2),
                List.of()
        );

        NormalizedDocument normalized = service.normalize(parsed);

        assertThat(normalized.content()).hasSize(3);
        assertThat(normalized.content().get(0).normalizedText()).isEqualTo("Flow Rate");
        assertThat(normalized.content().get(0).source().sheetName()).isEqualTo("PumpSpecs");
        assertThat(normalized.content().get(1).normalizedText()).isEqualTo("100.50 m³/h");
        assertThat(normalized.content().get(1).source().rowNumber()).isEqualTo(1);
        assertThat(normalized.content().get(1).source().columnNumber()).isEqualTo(2);
        assertThat(normalized.content().get(1).source().cellReference()).isEqualTo("B1");
        assertThat(normalized.content().get(2).normalizedText()).isEqualTo("007.50 kW");
        assertThat(normalized.content().get(2).source().sheetName()).isEqualTo("Commercial");
        assertThat(normalized.content().get(2).source().cellReference()).isEqualTo("A4");
        assertThat(normalized.content()).allMatch(block -> !block.ocrApplied());
    }

    @Test
    void handlesEmptyNullAndBlankContentBlocksSafelyAndIsIdempotent() {
        ParsedTextBlock blankBlock = new ParsedTextBlock("   \t\r\n  ", SourceLocation.forPdfPage(1));
        ParsedTextBlock nullTextBlock = new ParsedTextBlock(null, SourceLocation.forPdfPage(2));

        ParsedDocument parsed = new ParsedDocument(
                "sparse.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(),
                List.of(),
                List.of(blankBlock, nullTextBlock),
                null
        );

        NormalizedDocument normalized = service.normalize(parsed);

        assertThat(normalized.warnings()).isEmpty();
        assertThat(normalized.content()).hasSize(2);
        assertThat(normalized.content().get(0).normalizedText()).isEmpty();
        assertThat(normalized.content().get(0).source()).isEqualTo(SourceLocation.forPdfPage(1));
        assertThat(normalized.content().get(1).originalText()).isEmpty();
        assertThat(normalized.content().get(1).normalizedText()).isEmpty();

        // Check idempotency by re-normalizing normalized text through service
        ParsedDocument reParsed = new ParsedDocument(
                normalized.documentName(),
                normalized.documentFormat(),
                normalized.parsingStatus(),
                List.of(),
                List.of(),
                normalized.content().stream()
                        .map(b -> new ParsedTextBlock(b.normalizedText(), b.source()))
                        .toList(),
                normalized.warnings()
        );
        NormalizedDocument secondPass = service.normalize(reParsed);
        assertThat(secondPass.content()).extracting(NormalizedTextBlock::normalizedText)
                .containsExactly("", "");
    }
}
