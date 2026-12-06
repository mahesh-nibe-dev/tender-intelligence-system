package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.dto.TenderExtractionResponse;
import com.tis.tenderintelligence.model.BiddingConditionExtractionResult;
import com.tis.tenderintelligence.model.NormalizedDocument;
import com.tis.tenderintelligence.model.ParsedDocument;
import com.tis.tenderintelligence.model.PumpExtractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Orchestrates the complete end-to-end tender analysis workflow across existing pipeline stages:
 * validation & parsing (including OCR delegation) → normalization → pump extraction →
 * bidding condition extraction → structured JSON DTO assembly & validation.
 */
@Service
public class TenderAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(TenderAnalysisService.class);

    private final DocumentParsingService documentParsingService;
    private final TextNormalizationService textNormalizationService;
    private final PumpRequirementExtractionService pumpRequirementExtractionService;
    private final BiddingConditionExtractionService biddingConditionExtractionService;
    private final StructuredJsonGenerationService structuredJsonGenerationService;

    public TenderAnalysisService(
            DocumentParsingService documentParsingService,
            TextNormalizationService textNormalizationService,
            PumpRequirementExtractionService pumpRequirementExtractionService,
            BiddingConditionExtractionService biddingConditionExtractionService,
            StructuredJsonGenerationService structuredJsonGenerationService) {
        this.documentParsingService = documentParsingService;
        this.textNormalizationService = textNormalizationService;
        this.pumpRequirementExtractionService = pumpRequirementExtractionService;
        this.biddingConditionExtractionService = biddingConditionExtractionService;
        this.structuredJsonGenerationService = structuredJsonGenerationService;
    }

    public TenderExtractionResponse analyzeTender(MultipartFile file) {
        ParsedDocument parsed = documentParsingService.parseToParsedDocument(file);
        NormalizedDocument normalized = textNormalizationService.normalize(parsed);
        PumpExtractionResult pumpResult = pumpRequirementExtractionService.extract(normalized);
        BiddingConditionExtractionResult biddingResult = biddingConditionExtractionService.extract(normalized);
        TenderExtractionResponse response = structuredJsonGenerationService.buildResponse(pumpResult, biddingResult);

        log.info("Completed end-to-end tender analysis format={} status={} pumps={} conditions={} unresolved={} warnings={}",
                response.document().format(),
                response.document().parsingStatus(),
                response.extractionSummary().pumpCount(),
                response.extractionSummary().biddingConditionCount(),
                response.extractionSummary().totalUnresolvedCount(),
                response.extractionSummary().warningCount());

        return response;
    }
}
