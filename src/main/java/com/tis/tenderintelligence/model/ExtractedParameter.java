package com.tis.tenderintelligence.model;

import java.util.List;

public record ExtractedParameter(
        PumpParameterType parameterType,
        String parameterName,
        String rawValue,
        String numericValue,
        String unit,
        ExtractionStatus status,
        SourceLocation source,
        List<ExtractedParameter> conflictingValues,
        String note
) {
    public static ExtractedParameter extracted(
            PumpParameterType parameterType,
            String parameterName,
            String rawValue,
            String numericValue,
            String unit,
            SourceLocation source) {
        return new ExtractedParameter(
                parameterType,
                parameterName,
                rawValue,
                numericValue,
                unit,
                ExtractionStatus.EXTRACTED,
                source,
                List.of(),
                null
        );
    }

    public ExtractedParameter asAmbiguous(String reason) {
        return new ExtractedParameter(
                parameterType,
                parameterName,
                rawValue,
                numericValue,
                unit,
                ExtractionStatus.AMBIGUOUS,
                source,
                conflictingValues,
                reason
        );
    }
}
