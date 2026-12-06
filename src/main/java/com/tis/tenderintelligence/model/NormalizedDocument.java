package com.tis.tenderintelligence.model;

import java.util.List;

public record NormalizedDocument(
        String documentName,
        DocumentFormat documentFormat,
        ParsingStatus parsingStatus,
        List<NormalizedTextBlock> content,
        List<String> warnings
) {
}
