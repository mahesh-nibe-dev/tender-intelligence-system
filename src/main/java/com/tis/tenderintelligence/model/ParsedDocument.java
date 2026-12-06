package com.tis.tenderintelligence.model;

import java.util.List;

public record ParsedDocument(
        String documentName,
        DocumentFormat documentFormat,
        ParsingStatus parsingStatus,
        List<ParsedPage> pages,
        List<ParsedSheet> sheets,
        List<ParsedTextBlock> content,
        List<String> warnings
) {
}
