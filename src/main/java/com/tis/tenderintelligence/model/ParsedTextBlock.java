package com.tis.tenderintelligence.model;

public record ParsedTextBlock(
        String text,
        SourceLocation source
) {
}
