package com.tis.tenderintelligence.dto;

import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionCategory;
import com.tis.tenderintelligence.model.PumpRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

/**
 * Unified provisional structured response combining document metadata, Phase 7 pump
 * requirements, Phase 8 bidding conditions, unresolved items, summary metrics, and warnings.
 *
 * <p>This is an internal provisional contract pending official Challenge 2 JSON schema
 * confirmation (TIS-002B).
 */
public record TenderExtractionResponse(
        @NotBlank(message = "Schema version must not be blank")
        String schemaVersion,
        @NotNull(message = "Document metadata must not be null")
        @Valid
        DocumentMetadata document,
        @NotNull(message = "Extraction summary must not be null")
        @Valid
        ExtractionSummary extractionSummary,
        @NotNull(message = "Pump requirements list must not be null")
        List<PumpRequirement> pumpRequirements,
        @NotNull(message = "Bidding conditions list must not be null")
        List<BiddingCondition> biddingConditions,
        @NotNull(message = "Bidding conditions by category map must not be null")
        Map<BiddingConditionCategory, List<BiddingCondition>> biddingConditionsByCategory,
        @NotNull(message = "Missing bidding categories list must not be null")
        List<String> missingBiddingCategories,
        @NotNull(message = "Unresolved items list must not be null")
        @Valid
        List<UnresolvedItem> unresolvedItems,
        @NotNull(message = "Warnings list must not be null")
        @Valid
        List<ExtractionWarning> warnings
) {
    public static final String PROVISIONAL_SCHEMA_VERSION = "provisional-1.0";
}
