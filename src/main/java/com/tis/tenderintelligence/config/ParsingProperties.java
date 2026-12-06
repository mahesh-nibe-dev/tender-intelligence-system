package com.tis.tenderintelligence.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "tis.parsing")
public record ParsingProperties(
        String tempDir,

        @Positive(message = "Maximum PDF page limit must be positive")
        int maxPdfPages,

        @Positive(message = "PDF in-memory threshold must be positive")
        long pdfInMemoryThresholdBytes,

        @Min(value = 1, message = "Minimum text chars per page must be at least 1")
        int minTextCharsPerPage
) {
}
