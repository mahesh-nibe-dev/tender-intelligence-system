package com.tis.tenderintelligence.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.tis.tenderintelligence.exception.ErrorCode;
import com.tis.tenderintelligence.exception.OutputValidationException;
import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionExtractionResult;
import com.tis.tenderintelligence.model.BiddingConditionType;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ExtractedParameter;
import com.tis.tenderintelligence.model.ExtractionStatus;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.PumpExtractionResult;
import com.tis.tenderintelligence.model.PumpParameterType;
import com.tis.tenderintelligence.model.PumpRequirement;
import com.tis.tenderintelligence.model.SourceLocation;
import com.tis.tenderintelligence.service.StructuredJsonGenerationService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TenderExtractionResponseValidationTest {

    private final ObjectMapper objectMapper = JsonMapper.builder()
            .findAndAddModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
    private final StructuredJsonGenerationService service =
            new StructuredJsonGenerationService(objectMapper, validator);

    private static final Instant FIXED_TIME = Instant.parse("2026-12-06T09:15:00Z");

    @Test
    void constructsValidResponseWithZeroPumpsAndZeroConditions() {
        PumpExtractionResult pumpResult = new PumpExtractionResult(
                "blank-tender.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), List.of(), List.of());
        BiddingConditionExtractionResult biddingResult = new BiddingConditionExtractionResult(
                "blank-tender.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), Collections.emptyMap(), List.of(), List.of("BID_SECURITY"), List.of());

        TenderExtractionResponse response = service.buildResponse(pumpResult, biddingResult, FIXED_TIME);

        assertThat(response.schemaVersion()).isEqualTo(TenderExtractionResponse.PROVISIONAL_SCHEMA_VERSION);
        assertThat(response.document().fileName()).isEqualTo("blank-tender.pdf");
        assertThat(response.extractionSummary().pumpCount()).isZero();
        assertThat(response.extractionSummary().biddingConditionCount()).isZero();
        assertThat(response.pumpRequirements()).isEmpty();
        assertThat(response.biddingConditions()).isEmpty();
        assertThat(response.missingBiddingCategories()).containsExactly("BID_SECURITY");
    }

    @Test
    void rejectsNullExtractionResultsAndMismatchedDocumentMetadata() {
        BiddingConditionExtractionResult validBid = new BiddingConditionExtractionResult(
                "a.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), Collections.emptyMap(), List.of(), List.of(), List.of());
        PumpExtractionResult mismatchedPump = new PumpExtractionResult(
                "b.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), List.of(), List.of());

        assertThatThrownBy(() -> service.buildResponse(null, validBid))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.buildResponse(mismatchedPump, null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> service.buildResponse(mismatchedPump, validBid, FIXED_TIME))
                .isInstanceOf(OutputValidationException.class)
                .hasMessageContaining("documentName");
    }

    @Test
    void rejectsMissingRequiredMetadataViaJakartaValidation() {
        TenderExtractionResponse blankSchema = new TenderExtractionResponse(
                " ",
                new DocumentMetadata("sample.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS, FIXED_TIME),
                new ExtractionSummary(0, 0, 0, 0, 0, 0, 0),
                List.of(),
                List.of(),
                Collections.emptyMap(),
                List.of(),
                List.of(),
                List.of()
        );
        assertThatThrownBy(() -> service.toJson(blankSchema))
                .isInstanceOf(OutputValidationException.class)
                .extracting(ex -> ((OutputValidationException) ex).getErrorCode())
                .isEqualTo(ErrorCode.OUTPUT_VALIDATION_FAILED);

        TenderExtractionResponse nullMetadataFields = new TenderExtractionResponse(
                "provisional-1.0",
                new DocumentMetadata("", null, ParsingStatus.SUCCESS, null),
                new ExtractionSummary(0, 0, 0, 0, 0, 0, 0),
                List.of(),
                List.of(),
                Collections.emptyMap(),
                List.of(),
                List.of(),
                List.of()
        );
        assertThatThrownBy(() -> service.toJson(nullMetadataFields))
                .isInstanceOf(OutputValidationException.class)
                .hasMessageContaining("document");
    }

    @Test
    void rejectsPumpOrConditionMissingIdentityOrSourceProvenance() {
        PumpRequirement pumpMissingIdAndSource = new PumpRequirement(
                null, null, null, null, null,
                List.of(), List.of(), List.of(), List.of(), List.of(),
                List.of("pumpType"), List.of());

        PumpExtractionResult pumpResult = new PumpExtractionResult(
                "bad.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(pumpMissingIdAndSource), List.of(), List.of());
        BiddingConditionExtractionResult bidResult = new BiddingConditionExtractionResult(
                "bad.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), Collections.emptyMap(), List.of(), List.of(), List.of());

        assertThatThrownBy(() -> service.buildResponse(pumpResult, bidResult, FIXED_TIME))
                .isInstanceOf(OutputValidationException.class)
                .hasMessageContaining("pumpRequirements[0]");

        BiddingCondition conditionWithoutSource = BiddingCondition.extracted(
                BiddingConditionType.EMD, "EMD: INR 5,00,000", "5,00,000", "INR", null, null);
        BiddingConditionExtractionResult badBidResult = new BiddingConditionExtractionResult(
                "bad.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(conditionWithoutSource), Collections.emptyMap(), List.of(), List.of(), List.of());
        PumpExtractionResult cleanPumpResult = new PumpExtractionResult(
                "bad.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), List.of(), List.of());

        assertThatThrownBy(() -> service.buildResponse(cleanPumpResult, badBidResult, FIXED_TIME))
                .isInstanceOf(OutputValidationException.class)
                .hasMessageContaining("biddingConditions[0].source");
    }

    @Test
    void handlesNullCollectionsAndNullListElementsCleanly() {
        PumpExtractionResult nullElementResult = new PumpExtractionResult(
                "nulls.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                Arrays.asList((PumpRequirement) null), null, null);
        BiddingConditionExtractionResult emptyBid = new BiddingConditionExtractionResult(
                "nulls.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                null, null, null, null, null);

        assertThatThrownBy(() -> service.buildResponse(nullElementResult, emptyBid, FIXED_TIME))
                .isInstanceOf(OutputValidationException.class)
                .hasMessageContaining("pumpRequirements[0] must not be null");

        PumpExtractionResult validNullCollections = new PumpExtractionResult(
                "clean-nulls.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                null, null, null);
        BiddingConditionExtractionResult validBid = new BiddingConditionExtractionResult(
                "clean-nulls.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                null, null, null, null, null);
        TenderExtractionResponse response = service.buildResponse(validNullCollections, validBid, FIXED_TIME);
        assertThat(response.pumpRequirements()).isEmpty();
        assertThat(response.biddingConditions()).isEmpty();
        assertThat(response.unresolvedItems()).isEmpty();
        assertThat(response.warnings()).isEmpty();
    }

    @Test
    void permitsLegitimateMissingAmbiguousAndConflictingOutcomes() {
        SourceLocation page1 = SourceLocation.forPdfPage(1);
        ExtractedParameter flow = ExtractedParameter.extracted(
                PumpParameterType.FLOW_RATE, "Flow Rate", "150.00 m³/h", "150.00", "m³/h", page1);
        PumpRequirement pumpWithMissingFields = new PumpRequirement(
                "P-101", null, null, null, null,
                List.of(flow), List.of(), List.of(), List.of(), List.of(),
                List.of("pumpType", "head", "motorPower", "operatingConditions"),
                List.of(page1));
        BiddingCondition missingNetWorth = BiddingCondition.missing(
                BiddingConditionType.NET_WORTH, "Net Worth: Not specified", page1, null, "Explicitly missing");

        PumpExtractionResult pumpResult = new PumpExtractionResult(
                "sparse.pdf", DocumentFormat.PDF, ParsingStatus.PARTIAL_SUCCESS,
                List.of(pumpWithMissingFields), List.of(), List.of("OCR low confidence on page 2"));
        BiddingConditionExtractionResult bidResult = new BiddingConditionExtractionResult(
                "sparse.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(missingNetWorth), Collections.emptyMap(), List.of(), List.of(),
                List.of("OCR low confidence on page 2"));

        TenderExtractionResponse response = service.buildResponse(pumpResult, bidResult, FIXED_TIME);
        assertThat(response.document().parsingStatus()).isEqualTo(ParsingStatus.PARTIAL_SUCCESS);
        assertThat(response.extractionSummary().warningCount()).isEqualTo(1);
        assertThat(response.warnings().get(0).sourceStage()).isEqualTo("DOCUMENT_PIPELINE");
    }
}
