package com.tis.tenderintelligence.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ParsingStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

/**
 * Document-level metadata embedded in the provisional structured tender extraction response.
 */
public record DocumentMetadata(
        @NotBlank(message = "Document file name must not be blank")
        String fileName,
        @NotNull(message = "Document format must not be null")
        DocumentFormat format,
        @NotNull(message = "Parsing status must not be null")
        ParsingStatus parsingStatus,
        @NotNull(message = "Processed timestamp must not be null")
        @JsonFormat(shape = JsonFormat.Shape.STRING)
        Instant processedAt
) {
}
