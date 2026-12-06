package com.tis.tenderintelligence.extractor;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PumpIdentifierExtractorTest {

    private final PumpIdentifierExtractor extractor = new PumpIdentifierExtractor();

    @Test
    void extractsMultiplePumpTagFormatsWithoutConfusingTechnicalIdentifiers() {
        assertThat(extractor.extractTags("P-101")).containsExactly("P-101");
        assertThat(extractor.extractTags("P-102A and P-102B")).containsExactly("P-102A", "P-102B");
        assertThat(extractor.extractTags("Tag: P-101A/B")).containsExactly("P-101A/B");
        assertThat(extractor.extractTags("Equipment PU-01 / Pump #2")).containsExactly("PU-01", "Pump #2");

        // Technical standards/ratings must never be parsed as pump tags
        assertThat(extractor.extractTags("API 610 IP55 SS316L 400V/50Hz")).isEmpty();
    }

    @Test
    void extractsDescriptionPumpTypeQuantityAndDutyStandby() {
        assertThat(extractor.extractDescription("Main Cooling Water Pump"))
                .contains("Main Cooling Water Pump");
        assertThat(extractor.extractDescription("Pump Description: Slurry Booster Pump"))
                .contains("Slurry Booster Pump");
        assertThat(extractor.extractPumpType("Pump Type: Centrifugal Pump"))
                .contains("Centrifugal Pump");
        assertThat(extractor.extractQuantity("Number of pumps: 2"))
                .contains("2");
        assertThat(extractor.extractDutyStandby("Configuration: 1 Working + 1 Standby"))
                .contains("1 Working + 1 Standby");
    }

    @Test
    void splitsClausesWithoutBreakingFormattedNumbers() {
        assertThat(extractor.splitClauses("Flow: 1,500 GPM, Head: 80 m; Power: 37 kW"))
                .containsExactly("Flow: 1,500 GPM", "Head: 80 m", "Power: 37 kW");
    }
}
