package com.tis.tenderintelligence.controller;

import com.tis.tenderintelligence.dto.DocumentMetadata;
import com.tis.tenderintelligence.dto.ExtractionSummary;
import com.tis.tenderintelligence.dto.TenderExtractionResponse;
import com.tis.tenderintelligence.exception.CorruptedDocumentException;
import com.tis.tenderintelligence.exception.ErrorCode;
import com.tis.tenderintelligence.exception.FileSizeExceededException;
import com.tis.tenderintelligence.exception.InvalidFileException;
import com.tis.tenderintelligence.exception.OcrUnavailableException;
import com.tis.tenderintelligence.exception.OutputValidationException;
import com.tis.tenderintelligence.exception.UnsupportedFileTypeException;
import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionCategory;
import com.tis.tenderintelligence.model.BiddingConditionType;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ExtractedParameter;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.PumpParameterType;
import com.tis.tenderintelligence.model.PumpRequirement;
import com.tis.tenderintelligence.model.SourceLocation;
import com.tis.tenderintelligence.service.TenderAnalysisService;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TenderAnalysisController.class)
class TenderAnalysisControllerTest {

    private static final String ANALYZE_URL = "/api/v1/tenders/analyze";
    private static final Instant FIXED_TIME = Instant.parse("2026-12-06T10:15:00Z");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TenderAnalysisService tenderAnalysisService;

    @Test
    void analyzeValidPdfXlsxAndXlsReturnsStructuredProvisionalJson() throws Exception {
        for (DocumentFormat format : DocumentFormat.values()) {
            String filename = "tender." + format.getExtension();
            TenderExtractionResponse stubResponse = sampleResponse(filename, format);
            when(tenderAnalysisService.analyzeTender(any())).thenReturn(stubResponse);

            MockMultipartFile file = new MockMultipartFile(
                    "file", filename, format.getPrimaryMimeType(), new byte[] {1, 2, 3, 4});

            mockMvc.perform(multipart(ANALYZE_URL).file(file))
                    .andExpect(status().isOk())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                    .andExpect(jsonPath("$.schemaVersion").value("provisional-1.0"))
                    .andExpect(jsonPath("$.document.fileName").value(filename))
                    .andExpect(jsonPath("$.document.format").value(format.name()))
                    .andExpect(jsonPath("$.document.parsingStatus").value("SUCCESS"))
                    .andExpect(jsonPath("$.extractionSummary.pumpCount").value(1))
                    .andExpect(jsonPath("$.extractionSummary.biddingConditionCount").value(1))
                    .andExpect(jsonPath("$.pumpRequirements[0].pumpTag").value("P-101"))
                    .andExpect(jsonPath("$.biddingConditions[0].conditionType").value("EMD"))
                    .andExpect(jsonPath("$.biddingConditionsByCategory.BID_SECURITY[0].extractedValue").value("5,00,000"))
                    .andExpect(jsonPath("$.missingBiddingCategories").isArray())
                    .andExpect(jsonPath("$.unresolvedItems").isArray())
                    .andExpect(jsonPath("$.warnings").isArray());
        }
    }

    @Test
    void mapsValidationParsingOcrAndOutputErrorsToControlledJsonResponses() throws Exception {
        doThrow(new InvalidFileException(ErrorCode.MISSING_FILE, "Uploaded file must not be empty or missing"))
                .when(tenderAnalysisService).analyzeTender(isNull());

        mockMvc.perform(multipart(ANALYZE_URL))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("MISSING_FILE"))
                .andExpect(jsonPath("$.path").value(ANALYZE_URL));
        verify(tenderAnalysisService).analyzeTender(isNull());

        MockMultipartFile file = new MockMultipartFile("file", "test.pdf", "application/pdf", new byte[] {1});

        doThrow(new InvalidFileException(ErrorCode.EMPTY_FILE, "Uploaded file is empty"))
                .when(tenderAnalysisService).analyzeTender(any());
        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("EMPTY_FILE"));

        doThrow(new UnsupportedFileTypeException("Unsupported extension"))
                .when(tenderAnalysisService).analyzeTender(any());
        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.errorCode").value("UNSUPPORTED_FILE_TYPE"));

        doThrow(new FileSizeExceededException("File exceeds limit"))
                .when(tenderAnalysisService).analyzeTender(any());
        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.errorCode").value("FILE_TOO_LARGE"));

        doThrow(new InvalidFileException(ErrorCode.INVALID_FILE_SIGNATURE, "Signature mismatch"))
                .when(tenderAnalysisService).analyzeTender(any());
        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_FILE_SIGNATURE"));

        doThrow(new CorruptedDocumentException("Corrupt document"))
                .when(tenderAnalysisService).analyzeTender(any());
        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("CORRUPTED_DOCUMENT"));

        doThrow(new OcrUnavailableException("OCR unavailable"))
                .when(tenderAnalysisService).analyzeTender(any());
        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.errorCode").value("OCR_ENGINE_UNAVAILABLE"));

        doThrow(new OutputValidationException(ErrorCode.OUTPUT_VALIDATION_FAILED, "Validation failed"))
                .when(tenderAnalysisService).analyzeTender(any());
        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("OUTPUT_VALIDATION_FAILED"));

        doThrow(new IllegalStateException("internal sensitive path C:\\secret"))
                .when(tenderAnalysisService).analyzeTender(any());
        mockMvc.perform(multipart(ANALYZE_URL).file(file))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.errorCode").value("INTERNAL_SERVER_ERROR"))
                .andExpect(content().string(not(containsString("internal sensitive path"))));
    }

    private TenderExtractionResponse sampleResponse(String fileName, DocumentFormat format) {
        SourceLocation source = format == DocumentFormat.PDF
                ? SourceLocation.forPdfPage(1)
                : SourceLocation.forExcelCell("Specs", 2, 2, "B2");
        ExtractedParameter flow = ExtractedParameter.extracted(
                PumpParameterType.FLOW_RATE, "Flow Rate", "150.00 m³/h", "150.00", "m³/h", source);
        PumpRequirement pump = new PumpRequirement(
                "P-101", "Process Pump", "Centrifugal Pump", null, null,
                List.of(flow), List.of(), List.of(), List.of(), List.of(),
                List.of("head", "motorPower", "operatingConditions"), List.of(source));
        BiddingCondition emd = BiddingCondition.extracted(
                BiddingConditionType.EMD, "EMD: INR 5,00,000", "5,00,000", "INR", source, null);

        return new TenderExtractionResponse(
                TenderExtractionResponse.PROVISIONAL_SCHEMA_VERSION,
                new DocumentMetadata(fileName, format, ParsingStatus.SUCCESS, FIXED_TIME),
                new ExtractionSummary(1, 1, 0, 0, 0, 0, 0),
                List.of(pump),
                List.of(emd),
                Map.of(BiddingConditionCategory.BID_SECURITY, List.of(emd)),
                List.of("FINANCIAL_ELIGIBILITY"),
                List.of(),
                List.of());
    }
}
