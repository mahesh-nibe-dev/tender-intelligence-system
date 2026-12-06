package com.tis.tenderintelligence.controller;

import com.tis.tenderintelligence.dto.TenderExtractionResponse;
import com.tis.tenderintelligence.service.TenderAnalysisService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * REST controller exposing the end-to-end tender analysis endpoint (provisional contract
 * pending official Challenge 2 specification confirmation).
 */
@RestController
@RequestMapping("/api/v1/tenders")
public class TenderAnalysisController {

    private static final Logger log = LoggerFactory.getLogger(TenderAnalysisController.class);

    private final TenderAnalysisService tenderAnalysisService;

    public TenderAnalysisController(TenderAnalysisService tenderAnalysisService) {
        this.tenderAnalysisService = tenderAnalysisService;
    }

    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TenderExtractionResponse> analyzeTender(
            @RequestParam(value = "file", required = false) MultipartFile file) {
        log.debug("Received end-to-end tender analysis request");
        return ResponseEntity.ok(tenderAnalysisService.analyzeTender(file));
    }
}
