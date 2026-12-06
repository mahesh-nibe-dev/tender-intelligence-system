package com.tis.tenderintelligence.model;

public record NormalizedTextBlock(
        String originalText,
        String normalizedText,
        SourceLocation source,
        boolean ocrApplied
) {
}
