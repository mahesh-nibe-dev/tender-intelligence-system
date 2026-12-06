package com.tis.tenderintelligence.controller;

import com.tis.tenderintelligence.dto.DocumentParsingResponse;
import com.tis.tenderintelligence.service.DocumentParsingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentParsingController {

    private static final Logger log = LoggerFactory.getLogger(DocumentParsingController.class);

    private final DocumentParsingService documentParsingService;

    public DocumentParsingController(DocumentParsingService documentParsingService) {
        this.documentParsingService = documentParsingService;
    }

    @PostMapping(value = "/parse", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentParsingResponse> parseDocument(
            @RequestParam(value = "file", required = false) MultipartFile file) {
        log.debug("Received document parse request");
        return ResponseEntity.ok(documentParsingService.parseDocument(file));
    }
}
