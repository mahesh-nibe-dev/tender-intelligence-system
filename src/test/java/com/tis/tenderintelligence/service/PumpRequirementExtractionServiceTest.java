package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.extractor.PumpIdentifierExtractor;
import com.tis.tenderintelligence.extractor.PumpParameterExtractor;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ExtractedParameter;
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
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PumpRequirementExtractionServiceTest {

    private final PumpRequirementExtractionService service = new PumpRequirementExtractionService(
            new PumpIdentifierExtractor(),
            new PumpParameterExtractor()
    );

    @Test
    void extractsSinglePumpWithFlowHeadMissingFieldsAndPdfProvenance() {
        NormalizedDocument doc = new NormalizedDocument(
                "single-pump.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(new NormalizedTextBlock(
                        "P-101\nMain Cooling Water Pump\nCentrifugal Pump\nFlow: 150 GPM\nHead: 80 m",
                        "P-101\nMain Cooling Water Pump\nCentrifugal Pump\nFlow: 150 GPM\nHead: 80 m",
                        SourceLocation.forPdfPage(2),
                        false
                )),
                List.of()
        );

        PumpExtractionResult result = service.extract(doc);

        assertThat(result.pumps()).hasSize(1);
        assertThat(result.unresolvedParameters()).isEmpty();
        PumpRequirement pump = result.pumps().get(0);
        assertThat(pump.pumpTag()).isEqualTo("P-101");
        assertThat(pump.description()).isEqualTo("Main Cooling Water Pump");
        assertThat(pump.pumpType()).isEqualTo("Centrifugal Pump");
        assertThat(pump.hydraulicParameters()).hasSize(2);
        assertThat(pump.hydraulicParameters().get(0).rawValue()).isEqualTo("150 GPM");
        assertThat(pump.hydraulicParameters().get(0).source()).isEqualTo(SourceLocation.forPdfPage(2));
        assertThat(pump.hydraulicParameters().get(1).rawValue()).isEqualTo("80 m");
        assertThat(pump.missingCoreFields()).containsExactly("motorPower", "operatingConditions");
        assertThat(pump.sourceLocations()).containsExactly(SourceLocation.forPdfPage(2));
    }

    @Test
    void associatesMultiplePumpsSeparatelyWithoutCrossContamination() {
        NormalizedDocument doc = new NormalizedDocument(
                "multi-pump.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(
                        new NormalizedTextBlock("", "P-101:\nFlow: 150 GPM\nHead: 80 m\nMotor Power: 37 kW", SourceLocation.forPdfPage(1), false),
                        new NormalizedTextBlock("", "P-102A:\nFlow: 200 GPM\nHead: 95 m\nCasing: SS316L", SourceLocation.forPdfPage(2), false),
                        new NormalizedTextBlock("", "P-102B:\nFlow: 250 m³/h\nDesign Pressure: 16 bar", SourceLocation.forPdfPage(3), false)
                ),
                List.of()
        );

        PumpExtractionResult result = service.extract(doc);

        assertThat(result.pumps()).hasSize(3);
        assertThat(result.pumps().get(0).pumpTag()).isEqualTo("P-101");
        assertThat(result.pumps().get(0).hydraulicParameters())
                .extracting(ExtractedParameter::rawValue).containsExactly("150 GPM", "80 m");
        assertThat(result.pumps().get(0).motorParameters())
                .extracting(ExtractedParameter::rawValue).containsExactly("37 kW");

        assertThat(result.pumps().get(1).pumpTag()).isEqualTo("P-102A");
        assertThat(result.pumps().get(1).hydraulicParameters())
                .extracting(ExtractedParameter::rawValue).containsExactly("200 GPM", "95 m");
        assertThat(result.pumps().get(1).materialSpecifications())
                .extracting(ExtractedParameter::rawValue).containsExactly("SS316L");

        assertThat(result.pumps().get(2).pumpTag()).isEqualTo("P-102B");
        assertThat(result.pumps().get(2).hydraulicParameters())
                .extracting(ExtractedParameter::rawValue).containsExactly("250 m³/h", "16 bar");
    }

    @Test
    void detectsAndPreservesConflictingValuesForSamePump() {
        NormalizedDocument doc = new NormalizedDocument(
                "conflict.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(
                        new NormalizedTextBlock("", "P-101 Flow: 150 GPM", SourceLocation.forPdfPage(1), false),
                        new NormalizedTextBlock("", "P-101 Flow: 160 GPM", SourceLocation.forPdfPage(5), false)
                ),
                List.of()
        );

        PumpExtractionResult result = service.extract(doc);

        assertThat(result.pumps()).hasSize(1);
        ExtractedParameter flow = result.pumps().get(0).hydraulicParameters().get(0);
        assertThat(flow.parameterType()).isEqualTo(PumpParameterType.FLOW_RATE);
        assertThat(flow.status()).isEqualTo(ExtractionStatus.CONFLICTING);
        assertThat(flow.conflictingValues()).hasSize(2);
        assertThat(flow.conflictingValues().get(0).rawValue()).isEqualTo("150 GPM");
        assertThat(flow.conflictingValues().get(0).source()).isEqualTo(SourceLocation.forPdfPage(1));
        assertThat(flow.conflictingValues().get(1).rawValue()).isEqualTo("160 GPM");
        assertThat(flow.conflictingValues().get(1).source()).isEqualTo(SourceLocation.forPdfPage(5));
        assertThat(result.warnings()).anyMatch(w -> w.contains("Conflicting values") && w.contains("P-101"));
    }

    @Test
    void retainsAmbiguousParametersInUnresolvedListWhenNoSinglePumpContextExists() {
        NormalizedDocument doc = new NormalizedDocument(
                "ambiguous.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(
                        new NormalizedTextBlock("", "Scope includes P-101 and P-102", SourceLocation.forPdfPage(1), false),
                        new NormalizedTextBlock("", "Flow: 150 GPM\nHead: 80 m", SourceLocation.forPdfPage(2), false)
                ),
                List.of()
        );

        PumpExtractionResult result = service.extract(doc);

        assertThat(result.pumps()).hasSize(2);
        assertThat(result.pumps().get(0).hydraulicParameters()).isEmpty();
        assertThat(result.pumps().get(1).hydraulicParameters()).isEmpty();
        assertThat(result.unresolvedParameters()).hasSize(2);
        assertThat(result.unresolvedParameters()).allSatisfy(p -> {
            assertThat(p.status()).isEqualTo(ExtractionStatus.AMBIGUOUS);
            assertThat(p.source()).isEqualTo(SourceLocation.forPdfPage(2));
        });
    }

    @Test
    void extractsExcelRowsWithExactSheetRowColumnAndCellProvenance() {
        NormalizedDocument excelDoc = new NormalizedDocument(
                "pump-schedule.xlsx",
                DocumentFormat.XLSX,
                ParsingStatus.SUCCESS,
                List.of(
                        new NormalizedTextBlock("", "P-101A/B", SourceLocation.forExcelCell("PumpSpecs", 1, 1, "A1"), false),
                        new NormalizedTextBlock("", "Quantity: 2", SourceLocation.forExcelCell("PumpSpecs", 2, 1, "A2"), false),
                        new NormalizedTextBlock("", "Duty/Standby: 1 Working + 1 Standby", SourceLocation.forExcelCell("PumpSpecs", 3, 1, "A3"), false),
                        new NormalizedTextBlock("", "Flow Rate", SourceLocation.forExcelCell("PumpSpecs", 4, 1, "A4"), false),
                        new NormalizedTextBlock("", "007.50 m³/h", SourceLocation.forExcelCell("PumpSpecs", 4, 2, "B4"), false),
                        new NormalizedTextBlock("", "Operating Temperature", SourceLocation.forExcelCell("PumpSpecs", 5, 1, "A5"), false),
                        new NormalizedTextBlock("", "15-85 °C", SourceLocation.forExcelCell("PumpSpecs", 5, 2, "B5"), false),
                        new NormalizedTextBlock("", "API 610", SourceLocation.forExcelCell("PumpSpecs", 6, 1, "A6"), false)
                ),
                List.of()
        );

        PumpExtractionResult result = service.extract(excelDoc);

        assertThat(result.pumps()).hasSize(1);
        PumpRequirement pump = result.pumps().get(0);
        assertThat(pump.pumpTag()).isEqualTo("P-101A/B");
        assertThat(pump.quantity()).isEqualTo("2");
        assertThat(pump.dutyStandby()).isEqualTo("1 Working + 1 Standby");
        assertThat(pump.hydraulicParameters()).singleElement().satisfies(p -> {
            assertThat(p.rawValue()).isEqualTo("007.50 m³/h");
            assertThat(p.source()).isEqualTo(SourceLocation.forExcelCell("PumpSpecs", 4, 2, "B4"));
        });
        assertThat(pump.operatingConditions()).singleElement().satisfies(p -> {
            assertThat(p.rawValue()).isEqualTo("15-85 °C");
            assertThat(p.source()).isEqualTo(SourceLocation.forExcelCell("PumpSpecs", 5, 2, "B5"));
        });
        assertThat(pump.additionalRequirements()).singleElement().satisfies(p -> {
            assertThat(p.rawValue()).isEqualTo("API 610");
            assertThat(p.source()).isEqualTo(SourceLocation.forExcelCell("PumpSpecs", 6, 1, "A6"));
        });
    }

    @Test
    void handlesEmptyDocumentNullInputAndPhase6NormalizationIntegration() {
        assertThatThrownBy(() -> service.extract(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not be null");

        NormalizedDocument empty = new NormalizedDocument(
                "empty.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS, List.of(), List.of());
        PumpExtractionResult emptyResult = service.extract(empty);
        assertThat(emptyResult.pumps()).isEmpty();
        assertThat(emptyResult.unresolvedParameters()).isEmpty();

        // Phase 6 -> Phase 7 end-to-end flow
        TextNormalizationService normService =
                new TextNormalizationService(new WhitespaceNormalizer(), new UnitNormalizer());
        ParsedDocument parsed = new ParsedDocument(
                "raw.pdf",
                DocumentFormat.PDF,
                ParsingStatus.SUCCESS,
                List.of(),
                List.of(),
                List.of(new ParsedTextBlock(
                        "  PU-01\r\n  Flow :  100 M3/Hr  \r\n  Motor Power : 007.50 K.W. \r\n  Suction Pressure: -0.50 BAR ",
                        SourceLocation.forPdfPage(1))),
                List.of()
        );

        PumpExtractionResult integrated = service.extract(normService.normalize(parsed));
        assertThat(integrated.pumps()).hasSize(1);
        PumpRequirement pu01 = integrated.pumps().get(0);
        assertThat(pu01.pumpTag()).isEqualTo("PU-01");
        assertThat(pu01.hydraulicParameters()).extracting(ExtractedParameter::rawValue)
                .containsExactly("100 m³/h", "-0.50 bar");
        assertThat(pu01.motorParameters()).extracting(ExtractedParameter::rawValue)
                .containsExactly("007.50 kW");
    }
}
