package com.tis.tenderintelligence.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Structured non-fatal warning captured during document parsing, normalization, or extraction.
 */
public record ExtractionWarning(
        @NotBlank(message = "Warning source stage must not be blank")
        String sourceStage,
        @NotBlank(message = "Warning message must not be blank")
        String message
) {
}
