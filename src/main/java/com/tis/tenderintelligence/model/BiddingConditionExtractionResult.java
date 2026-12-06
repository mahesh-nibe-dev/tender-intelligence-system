package com.tis.tenderintelligence.model;

import java.util.List;
import java.util.Map;

/**
 * Provisional document-level result returned by {@code BiddingConditionExtractionService}.
 */
public record BiddingConditionExtractionResult(
        String documentName,
        DocumentFormat documentFormat,
        ParsingStatus parsingStatus,
        List<BiddingCondition> conditions,
        Map<BiddingConditionCategory, List<BiddingCondition>> conditionsByCategory,
        List<BiddingCondition> unresolvedConditions,
        List<String> missingCategories,
        List<String> warnings
) {
}
