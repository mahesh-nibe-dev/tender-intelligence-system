package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.dto.DocumentUploadResponse;
import com.tis.tenderintelligence.dto.DocumentUploadResponse.DocumentMetadata;
import com.tis.tenderintelligence.validation.FileValidationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentUploadService {

    private static final Logger log = LoggerFactory.getLogger(DocumentUploadService.class);
    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String VALIDATED_MESSAGE = "Document uploaded and validated successfully";

    private final FileValidationService fileValidationService;

    public DocumentUploadService(FileValidationService fileValidationService) {
        this.fileValidationService = fileValidationService;
    }

    public DocumentUploadResponse uploadAndValidate(MultipartFile file) {
        DocumentMetadata metadata = fileValidationService.validate(file);
        log.info("Validated uploaded document format={} sizeInBytes={}",
                metadata.format(), metadata.sizeInBytes());
        return new DocumentUploadResponse(STATUS_SUCCESS, VALIDATED_MESSAGE, metadata);
    }
}
