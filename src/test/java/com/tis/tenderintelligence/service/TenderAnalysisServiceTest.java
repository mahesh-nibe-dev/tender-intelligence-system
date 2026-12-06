package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.dto.DocumentMetadata;
import com.tis.tenderintelligence.dto.ExtractionSummary;
import com.tis.tenderintelligence.dto.ExtractionWarning;
import com.tis.tenderintelligence.dto.TenderExtractionResponse;
import com.tis.tenderintelligence.dto.UnresolvedItem;
import com.tis.tenderintelligence.exception.CorruptedDocumentException;
import com.tis.tenderintelligence.exception.ErrorCode;
import com.tis.tenderintelligence.exception.InvalidFileException;
import com.tis.tenderintelligence.exception.OcrUnavailableException;
import com.tis.tenderintelligence.exception.OutputValidationException;
import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionCategory;
import com.tis.tenderintelligence.model.BiddingConditionExtractionResult;
import com.tis.tenderintelligence.model.BiddingConditionType;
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
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenderAnalysisServiceTest {

    @Mock
    private DocumentParsingService documentParsingService;

    @Mock
    private TextNormalizationService textNormalizationService;

    @Mock
    private PumpRequirementExtractionService pumpRequirementExtractionService;

    @Mock
    private BiddingConditionExtractionService biddingConditionExtractionService;

    @Mock
    private StructuredJsonGenerationService structuredJsonGenerationService;

    @InjectMocks
    private TenderAnalysisService tenderAnalysisService;

    @Test
    void analyzesPdfXlsxAndXlsInStrictPipelineOrderPreservingNormalizedAndExtractedOutputs() {
        verifyFormatOrchestration("tender.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS);
        verifyFormatOrchestration("schedule.xlsx", DocumentFormat.XLSX, ParsingStatus.SUCCESS);
        verifyFormatOrchestration("legacy.xls", DocumentFormat.XLS, ParsingStatus.PARTIAL_SUCCESS);
    }

    @Test
    void preservesPartialStatusMissingAmbiguousConflictingAndUnresolvedData() {
        MockMultipartFile file = new MockMultipartFile("file", "partial.pdf", "application/pdf", new byte[] {1, 2, 3});
        SourceLocation page1 = SourceLocation.forPdfPage(1);
        SourceLocation page2 = SourceLocation.forPdfPage(2);

        ParsedDocument parsed = new ParsedDocument(
                "partial.pdf", DocumentFormat.PDF, ParsingStatus.PARTIAL_SUCCESS,
                List.of(), List.of(),
                List.of(new ParsedTextBlock("P-101 Flow: 150 m3/hr", page1)),
                List.of("Page 2 required OCR fallback"));
        NormalizedDocument normalized = new NormalizedDocument(
                "partial.pdf", DocumentFormat.PDF, ParsingStatus.PARTIAL_SUCCESS,
                List.of(new NormalizedTextBlock("P-101 Flow: 150 m3/hr", "P-101 Flow: 150 m³/h", page1, false)),
                List.of("Page 2 required OCR fallback"));

        ExtractedParameter conflictFlow = new ExtractedParameter(
                PumpParameterType.FLOW_RATE, "Flow Rate", "150 m³/h", "150", "m³/h",
                ExtractionStatus.CONFLICTING, page1,
                List.of(
                        ExtractedParameter.extracted(PumpParameterType.FLOW_RATE, "Flow Rate", "150 m³/h", "150", "m³/h", page1),
                        ExtractedParameter.extracted(PumpParameterType.FLOW_RATE, "Flow Rate", "160 m³/h", "160", "m³/h", page2)),
                "Conflicting values");
        PumpRequirement pump = new PumpRequirement(
                "P-101", null, null, null, null,
                List.of(conflictFlow), List.of(), List.of(), List.of(), List.of(),
                List.of("pumpType", "head", "motorPower", "operatingConditions"),
                List.of(page1, page2));
        ExtractedParameter unresolvedParam = ExtractedParameter.extracted(
                PumpParameterType.HEAD, "Head", "50 m", "50", "m", page2).asAmbiguous("Multi-pump context");

        PumpExtractionResult pumpResult = new PumpExtractionResult(
                "partial.pdf", DocumentFormat.PDF, ParsingStatus.PARTIAL_SUCCESS,
                List.of(pump), List.of(unresolvedParam), List.of("Page 2 required OCR fallback"));

        BiddingCondition ambiguousTurnover = BiddingCondition.ambiguous(
                BiddingConditionType.ANNUAL_TURNOVER,
                "Annual turnover of INR 5 crore during the previous three years.",
                "5", "INR crore", page1, null, "Ambiguous multi-year basis");
        BiddingConditionExtractionResult bidResult = new BiddingConditionExtractionResult(
                "partial.pdf", DocumentFormat.PDF, ParsingStatus.PARTIAL_SUCCESS,
                List.of(ambiguousTurnover),
                Map.of(BiddingConditionCategory.FINANCIAL_ELIGIBILITY, List.of(ambiguousTurnover)),
                List.of(),
                List.of("BID_SECURITY"),
                List.of("Page 2 required OCR fallback"));

        TenderExtractionResponse expectedResponse = new TenderExtractionResponse(
                TenderExtractionResponse.PROVISIONAL_SCHEMA_VERSION,
                new DocumentMetadata("partial.pdf", DocumentFormat.PDF, ParsingStatus.PARTIAL_SUCCESS, Instant.now()),
                new ExtractionSummary(1, 1, 1, 0, 1, 1, 1),
                List.of(pump),
                List.of(ambiguousTurnover),
                Map.of(BiddingConditionCategory.FINANCIAL_ELIGIBILITY, List.of(ambiguousTurnover)),
                List.of("BID_SECURITY"),
                List.of(UnresolvedItem.fromPumpParameter(unresolvedParam)),
                List.of(new ExtractionWarning("DOCUMENT_PIPELINE", "Page 2 required OCR fallback")));

        when(documentParsingService.parseToParsedDocument(file)).thenReturn(parsed);
        when(textNormalizationService.normalize(parsed)).thenReturn(normalized);
        when(pumpRequirementExtractionService.extract(normalized)).thenReturn(pumpResult);
        when(biddingConditionExtractionService.extract(normalized)).thenReturn(bidResult);
        when(structuredJsonGenerationService.buildResponse(pumpResult, bidResult)).thenReturn(expectedResponse);

        TenderExtractionResponse actual = tenderAnalysisService.analyzeTender(file);

        assertThat(actual).isSameAs(expectedResponse);
        assertThat(actual.document().parsingStatus()).isEqualTo(ParsingStatus.PARTIAL_SUCCESS);
        assertThat(actual.extractionSummary().conflictCount()).isEqualTo(1);
        assertThat(actual.unresolvedItems()).hasSize(1);
    }

    @Test
    void stopsPipelineImmediatelyWhenAnyStageFails() {
        MockMultipartFile file = new MockMultipartFile("file", "bad.pdf", "application/pdf", new byte[] {1});
        when(documentParsingService.parseToParsedDocument(file))
                .thenThrow(new InvalidFileException(ErrorCode.INVALID_FILE_SIGNATURE, "Bad signature"));

        assertThatThrownBy(() -> tenderAnalysisService.analyzeTender(file))
                .isInstanceOf(InvalidFileException.class);
        verifyNoInteractions(
                textNormalizationService,
                pumpRequirementExtractionService,
                biddingConditionExtractionService,
                structuredJsonGenerationService);

        MockMultipartFile corruptFile = new MockMultipartFile("file", "corrupt.pdf", "application/pdf", new byte[] {2});
        when(documentParsingService.parseToParsedDocument(corruptFile))
                .thenThrow(new CorruptedDocumentException("Corrupt PDF"));
        assertThatThrownBy(() -> tenderAnalysisService.analyzeTender(corruptFile))
                .isInstanceOf(CorruptedDocumentException.class);

        MockMultipartFile scannedFile = new MockMultipartFile("file", "scan.pdf", "application/pdf", new byte[] {3});
        when(documentParsingService.parseToParsedDocument(scannedFile))
                .thenThrow(new OcrUnavailableException("OCR disabled"));
        assertThatThrownBy(() -> tenderAnalysisService.analyzeTender(scannedFile))
                .isInstanceOf(OcrUnavailableException.class);

        ParsedDocument parsed = new ParsedDocument(
                "ok.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), List.of(), List.of(), List.of());
        NormalizedDocument normalized = new NormalizedDocument(
                "ok.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS, List.of(), List.of());
        PumpExtractionResult pumpResult = new PumpExtractionResult(
                "ok.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS, List.of(), List.of(), List.of());
        BiddingConditionExtractionResult bidResult = new BiddingConditionExtractionResult(
                "ok.pdf", DocumentFormat.PDF, ParsingStatus.SUCCESS,
                List.of(), Collections.emptyMap(), List.of(), List.of(), List.of());

        MockMultipartFile okFile = new MockMultipartFile("file", "ok.pdf", "application/pdf", new byte[] {4});
        when(documentParsingService.parseToParsedDocument(okFile)).thenReturn(parsed);
        when(textNormalizationService.normalize(parsed)).thenReturn(normalized);
        when(pumpRequirementExtractionService.extract(normalized)).thenReturn(pumpResult);
        when(biddingConditionExtractionService.extract(normalized)).thenReturn(bidResult);
        when(structuredJsonGenerationService.buildResponse(pumpResult, bidResult))
                .thenThrow(new OutputValidationException(ErrorCode.OUTPUT_VALIDATION_FAILED, "Invalid output"));

        assertThatThrownBy(() -> tenderAnalysisService.analyzeTender(okFile))
                .isInstanceOf(OutputValidationException.class);
    }

    private void verifyFormatOrchestration(String filename, DocumentFormat format, ParsingStatus status) {
        MockMultipartFile file = new MockMultipartFile("file", filename, format.getPrimaryMimeType(), new byte[] {1, 2});
        ParsedDocument parsed = new ParsedDocument(
                filename, format, status, List.of(), List.of(), List.of(), List.of());
        NormalizedDocument normalized = new NormalizedDocument(
                filename, format, status, List.of(), List.of());
        PumpExtractionResult pumpResult = new PumpExtractionResult(
                filename, format, status, List.of(), List.of(), List.of());
        BiddingConditionExtractionResult bidResult = new BiddingConditionExtractionResult(
                filename, format, status, List.of(), Collections.emptyMap(), List.of(), List.of(), List.of());
        TenderExtractionResponse expected = new TenderExtractionResponse(
                TenderExtractionResponse.PROVISIONAL_SCHEMA_VERSION,
                new DocumentMetadata(filename, format, status, Instant.parse("2026-12-06T10:00:00Z")),
                new ExtractionSummary(0, 0, 0, 0, 0, 0, 0),
                List.of(),
                List.of(),
                Collections.emptyMap(),
                List.of(),
                List.of(),
                List.of());

        when(documentParsingService.parseToParsedDocument(file)).thenReturn(parsed);
        when(textNormalizationService.normalize(parsed)).thenReturn(normalized);
        when(pumpRequirementExtractionService.extract(normalized)).thenReturn(pumpResult);
        when(biddingConditionExtractionService.extract(normalized)).thenReturn(bidResult);
        when(structuredJsonGenerationService.buildResponse(pumpResult, bidResult)).thenReturn(expected);

        TenderExtractionResponse result = tenderAnalysisService.analyzeTender(file);
        assertThat(result).isSameAs(expected);

        InOrder order = inOrder(
                documentParsingService,
                textNormalizationService,
                pumpRequirementExtractionService,
                biddingConditionExtractionService,
                structuredJsonGenerationService);
        order.verify(documentParsingService).parseToParsedDocument(file);
        order.verify(textNormalizationService).normalize(parsed);
        order.verify(pumpRequirementExtractionService).extract(normalized);
        order.verify(biddingConditionExtractionService).extract(normalized);
        order.verify(structuredJsonGenerationService).buildResponse(pumpResult, bidResult);
    }
}
