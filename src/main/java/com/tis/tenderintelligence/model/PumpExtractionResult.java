package com.tis.tenderintelligence.model;

import java.util.List;

public record PumpExtractionResult(
        String documentName,
        DocumentFormat documentFormat,
        ParsingStatus parsingStatus,
        List<PumpRequirement> pumps,
        List<ExtractedParameter> unresolvedParameters,
        List<String> warnings
) {
}
