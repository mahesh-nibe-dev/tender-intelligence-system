package com.tis.tenderintelligence.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tis.tenderintelligence.dto.TenderExtractionResponse;
import com.tis.tenderintelligence.model.BiddingConditionExtractionResult;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.NormalizedDocument;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.PumpExtractionResult;
import com.tis.tenderintelligence.model.SourceLocation;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class StructuredJsonGenerationServiceTest {

    @Autowired
    private TextNormalizationService normalizationService;

    @Autowired
    private PumpRequirementExtractionService pumpService;

    @Autowired
    private BiddingConditionExtractionService biddingService;

    @Autowired
    private StructuredJsonGenerationService jsonService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final Instant FIXED_TIMESTAMP = Instant.parse("2026-12-06T09:15:00Z");

    @Test
    void generatesUnifiedJsonCombiningPhase7AndPhase8WithPdfProvenanceAndPrecision() throws Exception {
        ParsedDocument parsedPdf = new ParsedDocument(
                "tender-alpha.pdf",
                DocumentFormat.PDF,
                ParsingStatus.PARTIAL_SUCCESS,
                List.of(),
                List.of(),
                List.of(
                        new ParsedTextBlock(
                                "P-101: Centrifugal Pump\r\nFlow rate: 150.00 m3/hr\nHead: 45 m\nMotor power: 007.50 kW\nOperating temperature: 15-85 deg C\nCasing: SS316L",
                                SourceLocation.forPdfPage(1)),
                        new ParsedTextBlock(
                                "Flow rate: 200 m³/h",
                                SourceLocation.forPdfPage(2)),
                        new ParsedTextBlock(
                                "Section 2: Bid Security\nBidder must submit an EMD of INR 5,00,000 valid for 180 days.\nBid submission deadline: 2026-12-20 14:00 UTC.\nLiquidated damages: 0.50% per week up to maximum 5.0%.",
                                SourceLocation.forPdfPage(3)),
                        new ParsedTextBlock(
                                "Addendum: EMD = INR 7,00,000.\nBidder shall adhere to supplementary compliance notes.",
                                SourceLocation.forPdfPage(4))
                ),
                List.of("Page 2 required OCR fallback")
        );

        NormalizedDocument normalized = normalizationService.normalize(parsedPdf);
        PumpExtractionResult pumpResult = pumpService.extract(normalized);
        BiddingConditionExtractionResult biddingResult = biddingService.extract(normalized);

        String json = jsonService.generateJson(pumpResult, biddingResult, FIXED_TIMESTAMP);
        JsonNode root = objectMapper.readTree(json);

        assertThat(root.get("schemaVersion").asText()).isEqualTo("provisional-1.0");
        assertThat(root.path("document").path("fileName").asText()).isEqualTo("tender-alpha.pdf");
        assertThat(root.path("document").path("format").asText()).isEqualTo("PDF");
        assertThat(root.path("document").path("parsingStatus").asText()).isEqualTo("PARTIAL_SUCCESS");
        assertThat(root.path("document").path("processedAt").asText()).isEqualTo("2026-12-06T09:15:00Z");

        JsonNode summary = root.path("extractionSummary");
        assertThat(summary.path("pumpCount").asInt()).isEqualTo(1);
        assertThat(summary.path("biddingConditionCount").asInt()).isEqualTo(4);
        assertThat(summary.path("unresolvedParameterCount").asInt()).isZero();
        assertThat(summary.path("unresolvedConditionCount").asInt()).isEqualTo(1);
        assertThat(summary.path("totalUnresolvedCount").asInt()).isEqualTo(1);
        assertThat(summary.path("conflictCount").asInt()).isEqualTo(2);
        assertThat(summary.path("warningCount").asInt()).isEqualTo(4);

        JsonNode pump = root.path("pumpRequirements").get(0);
        assertThat(pump.path("pumpTag").asText()).isEqualTo("P-101");
        assertThat(pump.path("pumpType").asText()).isEqualTo("Centrifugal Pump");
        assertThat(pump.path("quantity").isNull()).isTrue();

        JsonNode flowParam = findJsonNodeByField(pump.path("hydraulicParameters"), "parameterType", "FLOW_RATE");
        assertThat(flowParam.path("status").asText()).isEqualTo("CONFLICTING");
        assertThat(flowParam.path("numericValue").isTextual()).isTrue();
        assertThat(flowParam.path("numericValue").asText()).isEqualTo("150.00");
        assertThat(flowParam.path("conflictingValues")).hasSize(2);
        assertThat(flowParam.path("conflictingValues").get(0).path("source").path("pageNumber").asInt()).isEqualTo(1);
        assertThat(flowParam.path("conflictingValues").get(1).path("source").path("pageNumber").asInt()).isEqualTo(2);

        JsonNode motorParam = findJsonNodeByField(pump.path("motorParameters"), "parameterType", "MOTOR_POWER");
        assertThat(motorParam.path("numericValue").asText()).isEqualTo("007.50");

        JsonNode tempParam = findJsonNodeByField(
                pump.path("operatingConditions"), "parameterType", "OPERATING_TEMPERATURE");
        assertThat(tempParam.path("numericValue").asText()).isEqualTo("15-85");

        JsonNode emdCond = findJsonNodeByField(root.path("biddingConditions"), "conditionType", "EMD");
        assertThat(emdCond.path("category").asText()).isEqualTo("BID_SECURITY");
        assertThat(emdCond.path("status").asText()).isEqualTo("CONFLICTING");
        assertThat(emdCond.path("extractedValue").asText()).isEqualTo("5,00,000");
        assertThat(emdCond.path("conflictingConditions")).hasSize(2);
        assertThat(emdCond.path("conflictingConditions").get(0).path("source").path("pageNumber").asInt()).isEqualTo(3);
        assertThat(emdCond.path("conflictingConditions").get(1).path("source").path("pageNumber").asInt()).isEqualTo(4);

        JsonNode deadlineCond = findJsonNodeByField(
                root.path("biddingConditions"), "conditionType", "BID_SUBMISSION_DEADLINE");
        assertThat(deadlineCond.path("extractedValue").asText()).isEqualTo("2026-12-20 14:00 UTC");

        JsonNode ldCond = findJsonNodeByField(root.path("biddingConditions"), "conditionType", "LIQUIDATED_DAMAGES");
        assertThat(ldCond.path("extractedValue").asText()).isEqualTo("0.50");
        assertThat(ldCond.path("unit").asText()).isEqualTo("%");

        assertThat(root.path("biddingConditionsByCategory").has("BID_SECURITY")).isTrue();
        assertThat(root.path("missingBiddingCategories").isArray()).isTrue();

        JsonNode unresolved = root.path("unresolvedItems");
        assertThat(unresolved).hasSize(1);
        assertThat(unresolved.get(0).path("domain").asText()).isEqualTo("BIDDING_CONDITION");
        assertThat(unresolved.get(0).path("category").asText()).isEqualTo("OTHER_BIDDING_CONDITIONS");
        assertThat(unresolved.get(0).path("status").asText()).isEqualTo("AMBIGUOUS");
        assertThat(unresolved.get(0).path("source").path("pageNumber").asInt()).isEqualTo(4);

        JsonNode warnings = root.path("warnings");
        assertThat(warnings).hasSize(4);
        assertThat(findJsonNodeByField(warnings, "message", "Page 2 required OCR fallback")
                .path("sourceStage").asText()).isEqualTo("DOCUMENT_PIPELINE");
    }

    @Test
    void preservesExcelProvenanceAndUnresolvedPumpParametersInJson() throws Exception {
        ParsedDocument excelDoc = new ParsedDocument(
                "tender-schedule.xlsx",
                DocumentFormat.XLSX,
                ParsingStatus.SUCCESS,
                List.of(),
                List.of(),
                List.of(
                        new ParsedTextBlock("P-101 & P-102 summary", SourceLocation.forExcelCell("Pumps", 2, 1, "A2")),
                        new ParsedTextBlock("Flow rate", SourceLocation.forExcelCell("Pumps", 3, 1, "A3")),
                        new ParsedTextBlock("120 m3/h", SourceLocation.forExcelCell("Pumps", 3, 2, "B3")),
                        new ParsedTextBlock("EMD Amount", SourceLocation.forExcelCell("Commercial", 2, 1, "A2")),
                        new ParsedTextBlock("INR 2,50,000.00", SourceLocation.forExcelCell("Commercial", 2, 2, "B2"))
                ),
                List.of()
        );

        NormalizedDocument normalized = normalizationService.normalize(excelDoc);
        PumpExtractionResult pumpResult = pumpService.extract(normalized);
        BiddingConditionExtractionResult biddingResult = biddingService.extract(normalized);

        String json = jsonService.generateJson(pumpResult, biddingResult, FIXED_TIMESTAMP);
        JsonNode root = objectMapper.readTree(json);

        assertThat(root.path("extractionSummary").path("unresolvedParameterCount").asInt()).isEqualTo(1);
        assertThat(root.path("extractionSummary").path("unresolvedConditionCount").asInt()).isZero();

        JsonNode unresolvedItem = root.path("unresolvedItems").get(0);
        assertThat(unresolvedItem.path("domain").asText()).isEqualTo("PUMP_PARAMETER");
        assertThat(unresolvedItem.path("category").asText()).isEqualTo("FLOW_RATE");
        assertThat(unresolvedItem.path("numericValue").asText()).isEqualTo("120");
        assertThat(unresolvedItem.path("source").path("sheetName").asText()).isEqualTo("Pumps");
        assertThat(unresolvedItem.path("source").path("cellReference").asText()).isEqualTo("B3");
        assertThat(unresolvedItem.path("source").has("pageNumber")).isFalse();

        JsonNode emd = root.path("biddingConditions").get(0);
        assertThat(emd.path("extractedValue").asText()).isEqualTo("2,50,000.00");
        assertThat(emd.path("source").path("sheetName").asText()).isEqualTo("Commercial");
        assertThat(emd.path("source").path("rowNumber").asInt()).isEqualTo(2);
        assertThat(emd.path("source").path("columnNumber").asInt()).isEqualTo(2);
        assertThat(emd.path("source").path("cellReference").asText()).isEqualTo("B2");
    }

    @Test
    void serializesEmptyValidTenderDeterministicallyWithoutFailingValidation() throws Exception {
        ParsedDocument emptyDoc = new ParsedDocument(
                "no-matches.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), List.of(), List.of(new ParsedTextBlock("General cover letter.", SourceLocation.forPdfPage(1))),
                List.of());
        NormalizedDocument normalized = normalizationService.normalize(emptyDoc);
        PumpExtractionResult pumpResult = pumpService.extract(normalized);
        BiddingConditionExtractionResult biddingResult = biddingService.extract(normalized);

        TenderExtractionResponse response = jsonService.buildResponse(pumpResult, biddingResult, FIXED_TIMESTAMP);
        String firstJson = jsonService.toJson(response);
        String secondJson = jsonService.toJson(response);
        assertThat(firstJson).isEqualTo(secondJson);

        JsonNode root = objectMapper.readTree(firstJson);
        assertThat(root.path("pumpRequirements")).isEmpty();
        assertThat(root.path("biddingConditions")).isEmpty();
        assertThat(root.path("biddingConditionsByCategory").isObject()).isTrue();
        assertThat(root.path("biddingConditionsByCategory")).isEmpty();
        assertThat(root.path("unresolvedItems")).isEmpty();
        assertThat(root.path("missingBiddingCategories")).hasSize(7);
    }

    private static JsonNode findJsonNodeByField(JsonNode arrayNode, String fieldName, String expectedValue) {
        for (JsonNode item : arrayNode) {
            if (expectedValue.equals(item.path(fieldName).asText())) {
                return item;
            }
        }
        throw new AssertionError("No element with " + fieldName + "=" + expectedValue + " in " + arrayNode);
    }
}
