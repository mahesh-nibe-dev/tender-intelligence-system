package com.tis.tenderintelligence.model;

import java.util.List;

public record ParsedSheet(
        String sheetName,
        List<ParsedTextBlock> blocks
) {
}
