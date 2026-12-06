package com.tis.tenderintelligence.extractor;

import com.tis.tenderintelligence.model.ExtractedParameter;
import com.tis.tenderintelligence.model.PumpParameterType;
import com.tis.tenderintelligence.model.SourceLocation;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PumpParameterExtractorTest {

    private final PumpParameterExtractor extractor = new PumpParameterExtractor();
    private final SourceLocation pdfPage1 = SourceLocation.forPdfPage(1);

    @Test
    void extractsHydraulicAndMotorParametersPreservingPrecisionAndRanges() {
        List<ExtractedParameter> flow = extractor.extractFromClause("Flow Rate: 150 GPM", pdfPage1);
        List<ExtractedParameter> pressure = extractor.extractFromClause("Discharge Pressure: 0.0045 bar", pdfPage1);
        List<ExtractedParameter> power = extractor.extractFromClause("Motor Power: 007.50 kW", pdfPage1);
        List<ExtractedParameter> speed = extractor.extractFromClause("Rotational Speed: 2900 rpm", pdfPage1);
        List<ExtractedParameter> phase = extractor.extractFromClause("Motor Phase: 3-phase", pdfPage1);

        assertThat(flow).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.FLOW_RATE);
            assertThat(p.numericValue()).isEqualTo("150");
            assertThat(p.unit()).isEqualTo("GPM");
            assertThat(p.rawValue()).isEqualTo("150 GPM");
        });
        assertThat(pressure).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.DISCHARGE_PRESSURE);
            assertThat(p.numericValue()).isEqualTo("0.0045");
            assertThat(p.unit()).isEqualTo("bar");
        });
        assertThat(power).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.MOTOR_POWER);
            assertThat(p.numericValue()).isEqualTo("007.50");
            assertThat(p.unit()).isEqualTo("kW");
        });
        assertThat(speed).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.ROTATIONAL_SPEED);
            assertThat(p.numericValue()).isEqualTo("2900");
            assertThat(p.unit()).isEqualTo("rpm");
        });
        assertThat(phase).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.MOTOR_PHASE);
            assertThat(p.rawValue()).isEqualTo("3-phase");
        });
    }

    @Test
    void extractsAssignedAndUnassignedMaterialsWithoutGuessing() {
        assertThat(extractor.extractFromClause("Casing: SS316", pdfPage1)).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.MATERIAL_CASING);
            assertThat(p.rawValue()).isEqualTo("SS316");
        });
        assertThat(extractor.extractFromClause("Impeller: SS316L", pdfPage1)).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.MATERIAL_IMPELLER);
            assertThat(p.rawValue()).isEqualTo("SS316L");
        });
        assertThat(extractor.extractFromClause("Shaft: Duplex Stainless Steel", pdfPage1)).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.MATERIAL_SHAFT);
            assertThat(p.rawValue()).isEqualTo("Duplex Stainless Steel");
        });
        assertThat(extractor.extractFromClause("Mechanical seal: Silicon Carbide", pdfPage1)).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.MATERIAL_MECHANICAL_SEAL);
            assertThat(p.rawValue()).isEqualTo("Silicon Carbide");
        });
        assertThat(extractor.extractFromClause("Material: SS316L", pdfPage1)).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.MATERIAL_UNASSIGNED);
            assertThat(p.rawValue()).isEqualTo("SS316L");
        });
    }

    @Test
    void extractsOperatingConditionsIncludingRangesAndNegativeValues() {
        assertThat(extractor.extractFromClause("Fluid: Seawater", pdfPage1)).singleElement()
                .extracting(ExtractedParameter::parameterType).isEqualTo(PumpParameterType.FLUID_HANDLED);
        assertThat(extractor.extractFromClause("Operating Temperature: 15-85 °C", pdfPage1)).singleElement()
                .satisfies(p -> {
                    assertThat(p.parameterType()).isEqualTo(PumpParameterType.OPERATING_TEMPERATURE);
                    assertThat(p.numericValue()).isEqualTo("15-85");
                    assertThat(p.unit()).isEqualTo("°C");
                });
        assertThat(extractor.extractFromClause("Viscosity: 12.5 cP", pdfPage1)).singleElement()
                .extracting(ExtractedParameter::parameterType).isEqualTo(PumpParameterType.VISCOSITY);
        assertThat(extractor.extractFromClause("Specific Gravity: 1.05", pdfPage1)).singleElement()
                .extracting(ExtractedParameter::parameterType).isEqualTo(PumpParameterType.SPECIFIC_GRAVITY);
        assertThat(extractor.extractFromClause("NPSHa: 4.2 m", pdfPage1)).singleElement()
                .extracting(ExtractedParameter::parameterType).isEqualTo(PumpParameterType.NPSHA);
        assertThat(extractor.extractFromClause("Solids content: 2.5 %", pdfPage1)).singleElement()
                .extracting(ExtractedParameter::parameterType).isEqualTo(PumpParameterType.SOLIDS_CONTENT);
        assertThat(extractor.extractFromClause("pH: 6.5-8.5", pdfPage1)).singleElement()
                .satisfies(p -> {
                    assertThat(p.parameterType()).isEqualTo(PumpParameterType.PH);
                    assertThat(p.numericValue()).isEqualTo("6.5-8.5");
                });
    }

    @Test
    void preservesTechnicalIdentifiersAndIgnoresBiddingClauses() {
        List<ExtractedParameter> api = extractor.extractFromClause("API 610", pdfPage1);
        List<ExtractedParameter> ip = extractor.extractFromClause("IP55", pdfPage1);
        List<ExtractedParameter> supply = extractor.extractFromClause("Voltage: 400V/50Hz", pdfPage1);
        List<ExtractedParameter> bid = extractor.extractFromClause("Bid Bond: 2% EMD ISO 9001", pdfPage1);

        assertThat(api).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.ADDITIONAL_TECHNICAL_SPEC);
            assertThat(p.rawValue()).isEqualTo("API 610");
        });
        assertThat(ip).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.ADDITIONAL_TECHNICAL_SPEC);
            assertThat(p.rawValue()).isEqualTo("IP55");
        });
        assertThat(supply).singleElement().satisfies(p -> {
            assertThat(p.parameterType()).isEqualTo(PumpParameterType.ADDITIONAL_TECHNICAL_SPEC);
            assertThat(p.rawValue()).isEqualTo("400V/50Hz");
        });
        assertThat(bid).isEmpty();
    }
}
