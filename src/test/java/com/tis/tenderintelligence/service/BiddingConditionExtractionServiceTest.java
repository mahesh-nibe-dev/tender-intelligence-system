package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.extractor.BiddingConditionExtractor;
import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionCategory;
import com.tis.tenderintelligence.model.BiddingConditionExtractionResult;
import com.tis.tenderintelligence.model.BiddingConditionType;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ExtractionStatus;
import com.tis.tenderintelligence.model.NormalizedDocument;
import com.tis.tenderintelligence.model.NormalizedTextBlock;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.SourceLocation;
import com.tis.tenderintelligence.normalizer.UnitNormalizer;
import com.tis.tenderintelligence.normalizer.WhitespaceNormalizer;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BiddingConditionExtractionServiceTest {

    private final BiddingConditionExtractionService service =
            new BiddingConditionExtractionService(new BiddingConditionExtractor());
    private final TextNormalizationService normalizationService =
            new TextNormalizationService(new WhitespaceNormalizer(), new UnitNormalizer());

    @Test
    void extractsFullPdfTenderConditionsWithProvenanceAndExcludesPumpSpecs() {
        NormalizedDocument doc = new NormalizedDocument(
                "pump-tender.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(
                        block("P-101: Centrifugal Pump\nFlow rate: 150 m³/h\nHead: 45 m\nMotor power: 37 kW", 1),
                        block("Section 2: Bid Security\nBidder must submit an EMD of INR 5,00,000 valid for 180 days.", 2),
                        block("Minimum annual turnover: INR 10 crore.\nNet worth: INR 3 crore.\nPrevious supply experience of 5 years required.", 3),
                        block("Bidder must hold ISO 9001:2015 certification, OEM Authorization, GST and PAN registration.", 4),
                        block("Bid submission deadline: 20/12/2026 14:00 IST.\nTender validity: 90 days.\nBid opening date: 21/12/2026 11:00 IST.", 5),
                        block("Payment terms: 100% within 30 days of commissioning.\nPerformance Bank Guarantee: 10%.\nDelivery period: 12 weeks.\nWarranty period: 24 months.\nLiquidated damages: 0.50% per week.", 6),
                        block("Installation and commissioning at site shall be performed by the contractor.\nCustomer references: 3 client references required.", 7)
                ),
                List.of()
        );

        BiddingConditionExtractionResult result = service.extract(doc);

        assertThat(result.documentName()).isEqualTo("pump-tender.pdf");
        assertThat(result.missingCategories()).isEmpty();
        assertThat(result.conditions())
                .noneMatch(c -> c.originalText().contains("150 m³/h") || c.originalText().contains("37 kW"));

        BiddingCondition emd = findByType(result, BiddingConditionType.EMD);
        assertThat(emd.extractedValue()).isEqualTo("5,00,000");
        assertThat(emd.unit()).isEqualTo("INR");
        assertThat(emd.source()).isEqualTo(SourceLocation.forPdfPage(2));

        BiddingCondition deadline = findByType(result, BiddingConditionType.BID_SUBMISSION_DEADLINE);
        assertThat(deadline.extractedValue()).isEqualTo("20/12/2026 14:00 IST");
        assertThat(deadline.source()).isEqualTo(SourceLocation.forPdfPage(5));

        BiddingCondition ld = findByType(result, BiddingConditionType.LIQUIDATED_DAMAGES);
        assertThat(ld.extractedValue()).isEqualTo("0.50");
        assertThat(ld.unit()).isEqualTo("%");
        assertThat(ld.source()).isEqualTo(SourceLocation.forPdfPage(6));

        assertThat(result.conditionsByCategory()).containsKeys(
                BiddingConditionCategory.BID_SECURITY,
                BiddingConditionCategory.FINANCIAL_ELIGIBILITY,
                BiddingConditionCategory.EXPERIENCE_QUALIFICATION,
                BiddingConditionCategory.TECHNICAL_STATUTORY_ELIGIBILITY,
                BiddingConditionCategory.SUBMISSION_DEADLINE,
                BiddingConditionCategory.COMMERCIAL_CONDITIONS,
                BiddingConditionCategory.CONTRACTUAL_CONDITIONS
        );
    }

    @Test
    void pairsExcelLabelValueCellsPreservingCellProvenance() {
        SourceLocation a2 = SourceLocation.forExcelCell("Commercial", 2, 1, "A2");
        SourceLocation b2 = SourceLocation.forExcelCell("Commercial", 2, 2, "B2");
        SourceLocation a3 = SourceLocation.forExcelCell("Commercial", 3, 1, "A3");
        SourceLocation b3 = SourceLocation.forExcelCell("Commercial", 3, 2, "B3");
        SourceLocation a4 = SourceLocation.forExcelCell("Commercial", 4, 1, "A4");
        SourceLocation b4 = SourceLocation.forExcelCell("Commercial", 4, 2, "B4");
        SourceLocation a5 = SourceLocation.forExcelCell("Commercial", 5, 1, "A5");
        SourceLocation b5 = SourceLocation.forExcelCell("Commercial", 5, 2, "B5");

        NormalizedDocument excelDoc = new NormalizedDocument(
                "commercial-sheet.xlsx",
                DocumentFormat.XLSX,
                ParsingStatus.SUCCESS,
                List.of(
                        new NormalizedTextBlock("EMD Amount", "EMD Amount", a2, false),
                        new NormalizedTextBlock("INR 2,50,000.00", "INR 2,50,000.00", b2, false),
                        new NormalizedTextBlock("Bid Validity", "Bid Validity", a3, false),
                        new NormalizedTextBlock("120 days", "120 days", b3, false),
                        new NormalizedTextBlock("Liquidated Damages", "Liquidated Damages", a4, false),
                        new NormalizedTextBlock("0.50% per week", "0.50% per week", b4, false),
                        new NormalizedTextBlock("Net Worth", "Net Worth", a5, false),
                        new NormalizedTextBlock("Not specified", "Not specified", b5, false)
                ),
                List.of()
        );

        BiddingConditionExtractionResult result = service.extract(excelDoc);

        BiddingCondition emd = findByType(result, BiddingConditionType.EMD);
        assertThat(emd.extractedValue()).isEqualTo("2,50,000.00");
        assertThat(emd.unit()).isEqualTo("INR");
        assertThat(emd.source()).isEqualTo(b2);

        BiddingCondition validity = findByType(result, BiddingConditionType.TENDER_VALIDITY);
        assertThat(validity.extractedValue()).isEqualTo("120");
        assertThat(validity.unit()).isEqualTo("days");
        assertThat(validity.source()).isEqualTo(b3);

        BiddingCondition ld = findByType(result, BiddingConditionType.LIQUIDATED_DAMAGES);
        assertThat(ld.extractedValue()).isEqualTo("0.50");
        assertThat(ld.unit()).isEqualTo("%");
        assertThat(ld.source()).isEqualTo(b4);

        BiddingCondition netWorth = findByType(result, BiddingConditionType.NET_WORTH);
        assertThat(netWorth.status()).isEqualTo(ExtractionStatus.MISSING);
        assertThat(netWorth.extractedValue()).isNull();
        assertThat(netWorth.source()).isEqualTo(b5);
    }

    @Test
    void detectsConflictingValuesAcrossSectionsWhilePreservingAllCandidatesAndSources() {
        NormalizedDocument doc = new NormalizedDocument(
                "addendum-conflict.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(
                        block("Section A: EMD = INR 5 lakh.\nPerformance security: 10% of contract value.", 2),
                        block("Addendum 1: EMD = INR 7 lakh.\nPerformance security: 5% of contract value.", 11)
                ),
                List.of()
        );

        BiddingConditionExtractionResult result = service.extract(doc);

        BiddingCondition emd = findByType(result, BiddingConditionType.EMD);
        assertThat(emd.status()).isEqualTo(ExtractionStatus.CONFLICTING);
        assertThat(emd.conflictingConditions()).hasSize(2);
        assertThat(emd.conflictingConditions())
                .extracting(BiddingCondition::extractedValue)
                .containsExactly("5", "7");
        assertThat(emd.conflictingConditions())
                .extracting(BiddingCondition::source)
                .containsExactly(SourceLocation.forPdfPage(2), SourceLocation.forPdfPage(11));

        BiddingCondition pbg = findByType(result, BiddingConditionType.PERFORMANCE_SECURITY);
        assertThat(pbg.status()).isEqualTo(ExtractionStatus.CONFLICTING);
        assertThat(pbg.conflictingConditions()).hasSize(2);
        assertThat(result.warnings()).anyMatch(w -> w.contains("Conflicting values detected for Earnest Money Deposit (EMD)"));
    }

    @Test
    void deduplicatesRepeatedIdenticalConditionsAndPreservesAmbiguousAndMissingCategories() {
        NormalizedDocument doc = new NormalizedDocument(
                "dedup-and-missing.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(
                        block("EMD of INR 5,00,000 is required.", 1),
                        block("Summary: EMD = INR 5,00,000.", 8),
                        block("Bidder must comply with any extra commercial formalities issued later.", 9)
                ),
                List.of()
        );

        BiddingConditionExtractionResult result = service.extract(doc);

        List<BiddingCondition> emds = result.conditions().stream()
                .filter(c -> c.conditionType() == BiddingConditionType.EMD)
                .toList();
        assertThat(emds).hasSize(1);
        assertThat(emds.get(0).status()).isEqualTo(ExtractionStatus.EXTRACTED);
        assertThat(emds.get(0).extractedValue()).isEqualTo("5,00,000");

        NormalizedDocument scopedDoc = new NormalizedDocument(
                "multi-lot.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(
                        block("Lot 1: EMD = INR 5,00,000.", 1),
                        block("Lot 2: EMD = INR 5,00,000.", 2)
                ),
                List.of()
        );
        BiddingConditionExtractionResult scopedResult = service.extract(scopedDoc);
        assertThat(scopedResult.conditions()).filteredOn(c -> c.conditionType() == BiddingConditionType.EMD)
                .hasSize(2)
                .allMatch(c -> c.status() == ExtractionStatus.EXTRACTED);

        assertThat(result.unresolvedConditions()).hasSize(1);
        assertThat(result.unresolvedConditions().get(0).status()).isEqualTo(ExtractionStatus.AMBIGUOUS);
        assertThat(result.unresolvedConditions().get(0).source()).isEqualTo(SourceLocation.forPdfPage(9));

        assertThat(result.missingCategories()).contains(
                "FINANCIAL_ELIGIBILITY",
                "EXPERIENCE_QUALIFICATION",
                "TECHNICAL_STATUTORY_ELIGIBILITY",
                "SUBMISSION_DEADLINE",
                "COMMERCIAL_CONDITIONS",
                "CONTRACTUAL_CONDITIONS"
        );
    }

    @Test
    void handlesEmptyDocumentAndIntegratesCleanlyWithPhase6Normalization() {
        NormalizedDocument emptyDoc = new NormalizedDocument(
                "empty.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(),
                List.of()
        );
        BiddingConditionExtractionResult emptyResult = service.extract(emptyDoc);
        assertThat(emptyResult.conditions()).isEmpty();
        assertThat(emptyResult.unresolvedConditions()).isEmpty();
        assertThat(emptyResult.missingCategories()).hasSize(7);

        assertThatThrownBy(() -> service.extract(null))
                .isInstanceOf(IllegalArgumentException.class);

        ParsedDocument parsedDoc = new ParsedDocument(
                "normalized-bid.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(),
                List.of(),
                List.of(new ParsedTextBlock(
                        "EMD:   INR 5,00,000\r\nWarranty period:   24 months",
                        SourceLocation.forPdfPage(1))),
                List.of()
        );
        NormalizedDocument normalized = normalizationService.normalize(parsedDoc);
        BiddingConditionExtractionResult integrated = service.extract(normalized);

        assertThat(findByType(integrated, BiddingConditionType.EMD).extractedValue()).isEqualTo("5,00,000");
        assertThat(findByType(integrated, BiddingConditionType.WARRANTY_PERIOD).extractedValue()).isEqualTo("24");
    }

    private static NormalizedTextBlock block(String text, int page) {
        return new NormalizedTextBlock(text, text, SourceLocation.forPdfPage(page), false);
    }

    private static BiddingCondition findByType(BiddingConditionExtractionResult result, BiddingConditionType type) {
        return result.conditions().stream()
                .filter(c -> c.conditionType() == type)
                .findFirst()
                .orElseThrow(() -> new AssertionError("Missing condition of type " + type));
    }
}
