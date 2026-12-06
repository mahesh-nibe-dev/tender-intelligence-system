package com.tis.tenderintelligence.model;

import java.util.List;

/**
 * Immutable provisional model representing a single extracted or unresolved bidding condition
 * along with its original text, preserved value/unit, extraction status, and source provenance.
 */
public record BiddingCondition(
        BiddingConditionCategory category,
        BiddingConditionType conditionType,
        String conditionName,
        String originalText,
        String extractedValue,
        String unit,
        ExtractionStatus status,
        SourceLocation source,
        String context,
        List<BiddingCondition> conflictingConditions,
        String note
) {
    public static BiddingCondition extracted(
            BiddingConditionType type,
            String originalText,
            String extractedValue,
            String unit,
            SourceLocation source,
            String context) {
        return new BiddingCondition(
                type.category(),
                type,
                type.displayName(),
                originalText,
                extractedValue,
                unit,
                ExtractionStatus.EXTRACTED,
                source,
                context,
                List.of(),
                null
        );
    }

    public static BiddingCondition ambiguous(
            BiddingConditionType type,
            String originalText,
            String extractedValue,
            String unit,
            SourceLocation source,
            String context,
            String note) {
        return new BiddingCondition(
                type.category(),
                type,
                type.displayName(),
                originalText,
                extractedValue,
                unit,
                ExtractionStatus.AMBIGUOUS,
                source,
                context,
                List.of(),
                note
        );
    }

    public static BiddingCondition missing(
            BiddingConditionType type,
            String originalText,
            SourceLocation source,
            String context,
            String note) {
        return new BiddingCondition(
                type.category(),
                type,
                type.displayName(),
                originalText,
                null,
                null,
                ExtractionStatus.MISSING,
                source,
                context,
                List.of(),
                note
        );
    }
}
