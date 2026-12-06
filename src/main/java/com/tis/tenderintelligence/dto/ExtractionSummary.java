package com.tis.tenderintelligence.dto;

import jakarta.validation.constraints.Min;

/**
 * High-level extraction metrics computed consistently from Phase 7 and Phase 8 outputs.
 */
public record ExtractionSummary(
        @Min(value = 0, message = "Pump count must not be negative")
        int pumpCount,
        @Min(value = 0, message = "Bidding condition count must not be negative")
        int biddingConditionCount,
        @Min(value = 0, message = "Unresolved parameter count must not be negative")
        int unresolvedParameterCount,
        @Min(value = 0, message = "Unresolved condition count must not be negative")
        int unresolvedConditionCount,
        @Min(value = 0, message = "Total unresolved count must not be negative")
        int totalUnresolvedCount,
        @Min(value = 0, message = "Conflict count must not be negative")
        int conflictCount,
        @Min(value = 0, message = "Warning count must not be negative")
        int warningCount
) {
}
