package com.tis.tenderintelligence.extractor;

import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionCategory;
import com.tis.tenderintelligence.model.BiddingConditionType;
import com.tis.tenderintelligence.model.ExtractionStatus;
import com.tis.tenderintelligence.model.SourceLocation;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BiddingConditionExtractorTest {

    private final BiddingConditionExtractor extractor = new BiddingConditionExtractor();
    private static final SourceLocation PAGE_1 = SourceLocation.forPdfPage(1);

    @Test
    void extractsBidSecurityEmdAmountValidityExemptionAndBankGuarantee() {
        List<BiddingCondition> emdAndValidity = extractor.extractFromClause(
                "Bidder must submit an EMD of INR 5,00,000 valid for 180 days.",
                PAGE_1,
                "Bid Security");

        assertThat(emdAndValidity).extracting(BiddingCondition::conditionType)
                .containsExactly(BiddingConditionType.EMD, BiddingConditionType.BID_SECURITY_VALIDITY);

        BiddingCondition emd = emdAndValidity.get(0);
        assertThat(emd.category()).isEqualTo(BiddingConditionCategory.BID_SECURITY);
        assertThat(emd.extractedValue()).isEqualTo("5,00,000");
        assertThat(emd.unit()).isEqualTo("INR");
        assertThat(emd.status()).isEqualTo(ExtractionStatus.EXTRACTED);
        assertThat(emd.originalText()).isEqualTo("Bidder must submit an EMD of INR 5,00,000 valid for 180 days.");

        BiddingCondition validity = emdAndValidity.get(1);
        assertThat(validity.category()).isEqualTo(BiddingConditionCategory.BID_SECURITY);
        assertThat(validity.extractedValue()).isEqualTo("180");
        assertThat(validity.unit()).isEqualTo("days");

        List<BiddingCondition> exemption = extractor.extractFromClause(
                "EMD exemption applicable for valid MSME registered suppliers.",
                PAGE_1,
                null);
        assertThat(exemption).hasSize(1);
        assertThat(exemption.get(0).conditionType()).isEqualTo(BiddingConditionType.BID_SECURITY_EXEMPTION);

        List<BiddingCondition> bg = extractor.extractFromClause(
                "Bid Security may be furnished via an unconditional Bank Guarantee.",
                PAGE_1,
                null);
        assertThat(bg).extracting(BiddingCondition::conditionType)
                .containsExactly(BiddingConditionType.BANK_GUARANTEE);
    }

    @Test
    void extractsFinancialAndExperienceConditionsWithAmbiguityCheck() {
        List<BiddingCondition> clearTurnover = extractor.extractFromClause(
                "Minimum average annual turnover of INR 12.50 crore in the last 3 financial years.",
                PAGE_1,
                null);
        assertThat(clearTurnover).hasSize(1);
        assertThat(clearTurnover.get(0).conditionType()).isEqualTo(BiddingConditionType.ANNUAL_TURNOVER);
        assertThat(clearTurnover.get(0).extractedValue()).isEqualTo("12.50");
        assertThat(clearTurnover.get(0).unit()).isEqualTo("INR crore");
        assertThat(clearTurnover.get(0).status()).isEqualTo(ExtractionStatus.EXTRACTED);

        List<BiddingCondition> ambiguousTurnover = extractor.extractFromClause(
                "The bidder should have an annual turnover of INR 5 crore or above during the previous three years.",
                PAGE_1,
                null);
        assertThat(ambiguousTurnover).hasSize(1);
        assertThat(ambiguousTurnover.get(0).conditionType()).isEqualTo(BiddingConditionType.ANNUAL_TURNOVER);
        assertThat(ambiguousTurnover.get(0).extractedValue()).isEqualTo("5");
        assertThat(ambiguousTurnover.get(0).unit()).isEqualTo("INR crore");
        assertThat(ambiguousTurnover.get(0).status()).isEqualTo(ExtractionStatus.AMBIGUOUS);

        List<BiddingCondition> netWorth = extractor.extractFromClause(
                "Net worth must be at least INR 2.00 crore and positive.",
                PAGE_1,
                null);
        assertThat(netWorth).hasSize(1);
        assertThat(netWorth.get(0).conditionType()).isEqualTo(BiddingConditionType.NET_WORTH);
        assertThat(netWorth.get(0).extractedValue()).isEqualTo("2.00");
        assertThat(netWorth.get(0).unit()).isEqualTo("INR crore");

        List<BiddingCondition> experience = extractor.extractFromClause(
                "Bidder must have minimum 5 years of experience in installation and commissioning of centrifugal pumps.",
                PAGE_1,
                null);
        assertThat(experience).extracting(BiddingCondition::conditionType)
                .containsExactly(BiddingConditionType.YEARS_OF_EXPERIENCE);
        assertThat(experience.get(0).extractedValue()).isEqualTo("5");
        assertThat(experience.get(0).unit()).isEqualTo("years");

        List<BiddingCondition> projects = extractor.extractFromClause(
                "Bidder must have completed 3 similar projects of value INR 4 crore each.",
                PAGE_1,
                null);
        assertThat(projects).extracting(BiddingCondition::conditionType)
                .containsExactly(BiddingConditionType.COMPLETED_PROJECTS);
        assertThat(projects.get(0).extractedValue()).isEqualTo("4");
        assertThat(projects.get(0).unit()).isEqualTo("INR crore");
    }

    @Test
    void extractsStatutoryCertificationsDeadlinesAndSubmissionConditions() {
        List<BiddingCondition> isoAndOem = extractor.extractFromClause(
                "Bidder must hold ISO 9001:2015 and ISO 14001 certifications with valid OEM Authorization.",
                PAGE_1,
                null);
        assertThat(isoAndOem).extracting(BiddingCondition::conditionType)
                .containsExactlyInAnyOrder(
                        BiddingConditionType.ISO_CERTIFICATION,
                        BiddingConditionType.ISO_CERTIFICATION,
                        BiddingConditionType.OEM_AUTHORIZATION);
        assertThat(isoAndOem).filteredOn(c -> c.conditionType() == BiddingConditionType.ISO_CERTIFICATION)
                .extracting(BiddingCondition::extractedValue)
                .containsExactly("ISO 9001:2015", "ISO 14001");

        List<BiddingCondition> gstPan = extractor.extractFromClause(
                "Valid GST and PAN registration certificates are mandatory.",
                PAGE_1,
                null);
        assertThat(gstPan).extracting(BiddingCondition::conditionType)
                .containsExactlyInAnyOrder(
                        BiddingConditionType.GST_REGISTRATION,
                        BiddingConditionType.PAN_REGISTRATION);

        List<BiddingCondition> deadline = extractor.extractFromClause(
                "Bid submission deadline: 2026-12-20 14:00 UTC.",
                PAGE_1,
                null);
        assertThat(deadline).hasSize(1);
        assertThat(deadline.get(0).conditionType()).isEqualTo(BiddingConditionType.BID_SUBMISSION_DEADLINE);
        assertThat(deadline.get(0).extractedValue()).isEqualTo("2026-12-20 14:00 UTC");

        List<BiddingCondition> tenderValidity = extractor.extractFromClause(
                "Tender validity period: 90 calendar days from bid opening.",
                PAGE_1,
                null);
        assertThat(tenderValidity).hasSize(1);
        assertThat(tenderValidity.get(0).conditionType()).isEqualTo(BiddingConditionType.TENDER_VALIDITY);
        assertThat(tenderValidity.get(0).extractedValue()).isEqualTo("90");
        assertThat(tenderValidity.get(0).unit()).isEqualTo("calendar days");
    }

    @Test
    void extractsCommercialContractualConditionsPreservingPrecisionAndRanges() {
        List<BiddingCondition> pbg = extractor.extractFromClause(
                "Performance Bank Guarantee: 10% of contract price valid for 60 days beyond warranty period.",
                PAGE_1,
                null);
        assertThat(pbg).hasSize(1);
        assertThat(pbg.get(0).conditionType()).isEqualTo(BiddingConditionType.PERFORMANCE_SECURITY);
        assertThat(pbg.get(0).extractedValue()).isEqualTo("10");
        assertThat(pbg.get(0).unit()).isEqualTo("%");

        List<BiddingCondition> payment = extractor.extractFromClause(
                "Payment terms: 30% advance payment, 70% within 30 days of delivery.",
                PAGE_1,
                null);
        assertThat(payment).extracting(BiddingCondition::conditionType)
                .containsExactly(BiddingConditionType.PAYMENT_TERMS);
        assertThat(payment.get(0).extractedValue())
                .isEqualTo("30% advance payment, 70% within 30 days of delivery.");

        List<BiddingCondition> delivery = extractor.extractFromClause(
                "Delivery period: 12-16 weeks from purchase order.",
                PAGE_1,
                null);
        assertThat(delivery).hasSize(1);
        assertThat(delivery.get(0).conditionType()).isEqualTo(BiddingConditionType.DELIVERY_PERIOD);
        assertThat(delivery.get(0).extractedValue()).isEqualTo("12-16");
        assertThat(delivery.get(0).unit()).isEqualTo("weeks");

        List<BiddingCondition> warranty = extractor.extractFromClause(
                "Warranty period: 24 months from commissioning.",
                PAGE_1,
                null);
        assertThat(warranty).hasSize(1);
        assertThat(warranty.get(0).conditionType()).isEqualTo(BiddingConditionType.WARRANTY_PERIOD);
        assertThat(warranty.get(0).extractedValue()).isEqualTo("24");
        assertThat(warranty.get(0).unit()).isEqualTo("months");

        List<BiddingCondition> ld = extractor.extractFromClause(
                "Liquidated damages: 0.50% per week of delay up to maximum 5.0%.",
                PAGE_1,
                null);
        assertThat(ld).hasSize(1);
        assertThat(ld.get(0).conditionType()).isEqualTo(BiddingConditionType.LIQUIDATED_DAMAGES);
        assertThat(ld.get(0).extractedValue()).isEqualTo("0.50");
        assertThat(ld.get(0).unit()).isEqualTo("%");
        assertThat(ld.get(0).context()).contains("5.0%");

        List<BiddingCondition> inspection = extractor.extractFromClause(
                "Third-party inspection and witness performance test required prior to dispatch.",
                PAGE_1,
                null);
        assertThat(inspection).extracting(BiddingCondition::conditionType)
                .containsExactly(BiddingConditionType.INSPECTION_TESTING);

        List<BiddingCondition> other = extractor.extractFromClause(
                "Incoterms: CIF Mumbai Port.",
                PAGE_1,
                null);
        assertThat(other).hasSize(1);
        assertThat(other.get(0).category()).isEqualTo(BiddingConditionCategory.OTHER_BIDDING_CONDITIONS);
        assertThat(other.get(0).extractedValue()).isEqualTo("CIF Mumbai Port.");
    }

    @Test
    void excludesPumpTechnicalSpecificationsAndDetectsMissingOrAmbiguousValues() {
        List<String> pumpSpecLines = List.of(
                "P-101: Centrifugal pump, Flow rate: 150 m³/h, TDH: 45 m, API 610",
                "Motor power: 37 kW, 400V/50Hz, IP55, 2900 RPM",
                "Casing: SS316L, Impeller: CF8M",
                "Operating temperature: 15-85 °C, Specific gravity: 1.05"
        );
        for (String line : pumpSpecLines) {
            assertThat(extractor.extractFromClause(line, PAGE_1, null))
                    .as("Should exclude pump technical line: %s", line)
                    .isEmpty();
        }

        List<BiddingCondition> missingCond = extractor.extractFromClause(
                "Retention Money: Not specified", PAGE_1, null);
        assertThat(missingCond).hasSize(1);
        assertThat(missingCond.get(0).status()).isEqualTo(ExtractionStatus.MISSING);
        assertThat(missingCond.get(0).extractedValue()).isNull();

        List<BiddingCondition> ambiguousCond = extractor.extractFromClause(
                "Pre-bid meeting date: TBD", PAGE_1, null);
        assertThat(ambiguousCond).hasSize(1);
        assertThat(ambiguousCond.get(0).status()).isEqualTo(ExtractionStatus.AMBIGUOUS);

        List<BiddingCondition> unclassified = extractor.extractFromClause(
                "Bidder shall adhere to all supplementary commercial compliance instructions issued later.",
                PAGE_1,
                null);
        assertThat(unclassified).hasSize(1);
        assertThat(unclassified.get(0).conditionType()).isEqualTo(BiddingConditionType.UNCLASSIFIED);
        assertThat(unclassified.get(0).status()).isEqualTo(ExtractionStatus.AMBIGUOUS);
    }
}
