package com.tis.tenderintelligence.dto;

import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ParsedTextBlock;
import com.tis.tenderintelligence.model.ParsingStatus;
import java.util.List;

public record DocumentParsingResponse(
        String documentName,
        DocumentFormat documentFormat,
        ParsingStatus parsingStatus,
        List<ParsedTextBlock> content,
        List<String> warnings
) {
}
