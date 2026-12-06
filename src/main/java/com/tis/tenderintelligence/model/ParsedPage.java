package com.tis.tenderintelligence.model;

import java.util.List;

public record ParsedPage(
        int pageNumber,
        boolean ocrApplied,
        List<ParsedTextBlock> blocks
) {
}
