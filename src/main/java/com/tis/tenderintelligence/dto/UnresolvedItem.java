package com.tis.tenderintelligence.dto;

import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.ExtractedParameter;
import com.tis.tenderintelligence.model.ExtractionStatus;
import com.tis.tenderintelligence.model.SourceLocation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Unified provisional representation of an unresolved or ambiguous item from Phase 7 or Phase 8,
 * preserving domain identity, category, raw value/text, unit, status, context, and provenance.
 */
public record UnresolvedItem(
        @NotBlank(message = "Unresolved item domain must not be blank")
        String domain,
        @NotBlank(message = "Unresolved item category must not be blank")
        String category,
        @NotBlank(message = "Unresolved item type must not be blank")
        String itemType,
        @NotBlank(message = "Unresolved item name must not be blank")
        String name,
        String rawTextOrValue,
        String numericValue,
        String unit,
        @NotNull(message = "Unresolved item status must not be null")
        ExtractionStatus status,
        @NotNull(message = "Unresolved item source location must not be null")
        SourceLocation source,
        String context,
        String reason
) {
    public static UnresolvedItem fromPumpParameter(ExtractedParameter parameter) {
        if (parameter == null) {
            throw new IllegalArgumentException("ExtractedParameter must not be null");
        }
        String typeName = parameter.parameterType() == null ? "UNKNOWN" : parameter.parameterType().name();
        return new UnresolvedItem(
                "PUMP_PARAMETER",
                typeName,
                typeName,
                parameter.parameterName(),
                parameter.rawValue(),
                parameter.numericValue(),
                parameter.unit(),
                parameter.status(),
                parameter.source(),
                null,
                parameter.note()
        );
    }

    public static UnresolvedItem fromBiddingCondition(BiddingCondition condition) {
        if (condition == null) {
            throw new IllegalArgumentException("BiddingCondition must not be null");
        }
        return new UnresolvedItem(
                "BIDDING_CONDITION",
                condition.category() == null ? "UNKNOWN" : condition.category().name(),
                condition.conditionType() == null ? "UNKNOWN" : condition.conditionType().name(),
                condition.conditionName(),
                condition.originalText(),
                condition.extractedValue(),
                condition.unit(),
                condition.status(),
                condition.source(),
                condition.context(),
                condition.note()
        );
    }
}
