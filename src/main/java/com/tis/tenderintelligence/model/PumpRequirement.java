package com.tis.tenderintelligence.model;

import java.util.List;

public record PumpRequirement(
        String pumpTag,
        String description,
        String pumpType,
        String quantity,
        String dutyStandby,
        List<ExtractedParameter> hydraulicParameters,
        List<ExtractedParameter> motorParameters,
        List<ExtractedParameter> materialSpecifications,
        List<ExtractedParameter> operatingConditions,
        List<ExtractedParameter> additionalRequirements,
        List<String> missingCoreFields,
        List<SourceLocation> sourceLocations
) {
}
