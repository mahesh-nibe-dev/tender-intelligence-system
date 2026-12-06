package com.tis.tenderintelligence.dto;

import com.tis.tenderintelligence.model.DocumentFormat;

public record DocumentUploadResponse(
        String status,
        String message,
        DocumentMetadata document
) {
    public record DocumentMetadata(
            String originalFileName,
            DocumentFormat format,
            long sizeInBytes
    ) {
    }
}
