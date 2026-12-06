package com.tis.tenderintelligence.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tis.tenderintelligence.dto.DocumentMetadata;
import com.tis.tenderintelligence.dto.ExtractionSummary;
import com.tis.tenderintelligence.dto.ExtractionWarning;
import com.tis.tenderintelligence.dto.TenderExtractionResponse;
import com.tis.tenderintelligence.dto.UnresolvedItem;
import com.tis.tenderintelligence.exception.ErrorCode;
import com.tis.tenderintelligence.exception.OutputValidationException;
import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionCategory;
import com.tis.tenderintelligence.model.BiddingConditionExtractionResult;
import com.tis.tenderintelligence.model.DocumentFormat;
import com.tis.tenderintelligence.model.ExtractedParameter;
import com.tis.tenderintelligence.model.ExtractionStatus;
import com.tis.tenderintelligence.model.ParsingStatus;
import com.tis.tenderintelligence.model.PumpExtractionResult;
import com.tis.tenderintelligence.model.PumpRequirement;
import com.tis.tenderintelligence.model.SourceLocation;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Assembles, validates (Jakarta Validation + domain integrity), and serializes unified
 * provisional structured JSON outputs from Phase 7 and Phase 8 extraction results.
 */
@Service
public class StructuredJsonGenerationService {

    private static final Logger log = LoggerFactory.getLogger(StructuredJsonGenerationService.class);

    private final ObjectMapper objectMapper;
    private final Validator validator;

    public StructuredJsonGenerationService(ObjectMapper objectMapper, Validator validator) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "ObjectMapper must not be null");
        this.validator = Objects.requireNonNull(validator, "Validator must not be null");
    }

    public TenderExtractionResponse buildResponse(
            PumpExtractionResult pumpResult,
            BiddingConditionExtractionResult biddingResult) {
        return buildResponse(pumpResult, biddingResult, Instant.now());
    }

    public TenderExtractionResponse buildResponse(
            PumpExtractionResult pumpResult,
            BiddingConditionExtractionResult biddingResult,
            Instant processedAt) {
        if (pumpResult == null) {
            throw new IllegalArgumentException("PumpExtractionResult must not be null");
        }
        if (biddingResult == null) {
            throw new IllegalArgumentException("BiddingConditionExtractionResult must not be null");
        }

        DocumentMetadata metadata = buildDocumentMetadata(pumpResult, biddingResult, processedAt);

        List<PumpRequirement> pumps = safeCopy(pumpResult.pumps());
        List<BiddingCondition> conditions = safeCopy(biddingResult.conditions());
        Map<BiddingConditionCategory, List<BiddingCondition>> byCategory =
                safeImmutableCategoryMap(biddingResult.conditionsByCategory());
        List<String> missingBiddingCategories = safeCopy(biddingResult.missingCategories());

        List<ExtractedParameter> rawUnresolvedParams = safeCopy(pumpResult.unresolvedParameters());
        List<BiddingCondition> rawUnresolvedConditions = safeCopy(biddingResult.unresolvedConditions());
        List<UnresolvedItem> unresolvedItems = buildUnresolvedItems(rawUnresolvedParams, rawUnresolvedConditions);
        List<ExtractionWarning> warnings = mergeWarnings(pumpResult.warnings(), biddingResult.warnings());

        int conflictCount = countPumpConflicts(pumps) + countBiddingConflicts(conditions);
        ExtractionSummary summary = new ExtractionSummary(
                pumps.size(),
                conditions.size(),
                rawUnresolvedParams.size(),
                rawUnresolvedConditions.size(),
                unresolvedItems.size(),
                conflictCount,
                warnings.size()
        );

        TenderExtractionResponse response = new TenderExtractionResponse(
                TenderExtractionResponse.PROVISIONAL_SCHEMA_VERSION,
                metadata,
                summary,
                pumps,
                conditions,
                byCategory,
                missingBiddingCategories,
                unresolvedItems,
                warnings
        );

        validateResponse(response);

        log.info("Built structured tender response fileName={} pumps={} conditions={} unresolved={} conflicts={} warnings={}",
                metadata.fileName(),
                summary.pumpCount(),
                summary.biddingConditionCount(),
                summary.totalUnresolvedCount(),
                summary.conflictCount(),
                summary.warningCount());

        return response;
    }

    public String toJson(TenderExtractionResponse response) {
        if (response == null) {
            throw new OutputValidationException(
                    ErrorCode.OUTPUT_VALIDATION_FAILED,
                    "TenderExtractionResponse must not be null");
        }
        validateResponse(response);
        try {
            return objectMapper.writeValueAsString(response);
        } catch (JsonProcessingException ex) {
            throw new OutputValidationException(
                    ErrorCode.JSON_SERIALIZATION_FAILED,
                    "Failed to serialize structured tender extraction response",
                    ex);
        }
    }

    public String generateJson(
            PumpExtractionResult pumpResult,
            BiddingConditionExtractionResult biddingResult) {
        return toJson(buildResponse(pumpResult, biddingResult));
    }

    public String generateJson(
            PumpExtractionResult pumpResult,
            BiddingConditionExtractionResult biddingResult,
            Instant processedAt) {
        return toJson(buildResponse(pumpResult, biddingResult, processedAt));
    }

    public void validateResponse(TenderExtractionResponse response) {
        if (response == null) {
            throw new OutputValidationException(
                    ErrorCode.OUTPUT_VALIDATION_FAILED,
                    "TenderExtractionResponse must not be null");
        }

        Set<ConstraintViolation<TenderExtractionResponse>> violations = validator.validate(response);
        if (!violations.isEmpty()) {
            String details = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .sorted()
                    .collect(Collectors.joining("; "));
            throw new OutputValidationException(
                    ErrorCode.OUTPUT_VALIDATION_FAILED,
                    "Structured output validation failed: " + details);
        }

        List<String> integrityErrors = new ArrayList<>();
        validatePumpRequirements(response.pumpRequirements(), integrityErrors);
        validateBiddingConditions(response.biddingConditions(), integrityErrors);
        validateUnresolvedItems(response.unresolvedItems(), integrityErrors);

        if (!integrityErrors.isEmpty()) {
            throw new OutputValidationException(
                    ErrorCode.OUTPUT_VALIDATION_FAILED,
                    "Structured output validation failed: " + String.join("; ", integrityErrors));
        }
    }

    private DocumentMetadata buildDocumentMetadata(
            PumpExtractionResult pumpResult,
            BiddingConditionExtractionResult biddingResult,
            Instant processedAt) {
        String fileName = resolveConsistentValue(
                pumpResult.documentName(), biddingResult.documentName(), "documentName");
        DocumentFormat format = resolveConsistentObject(
                pumpResult.documentFormat(), biddingResult.documentFormat(), "documentFormat");
        ParsingStatus status = resolveParsingStatus(pumpResult.parsingStatus(), biddingResult.parsingStatus());
        return new DocumentMetadata(fileName, format, status, processedAt);
    }

    private String resolveConsistentValue(String first, String second, String fieldName) {
        boolean firstBlank = first == null || first.isBlank();
        boolean secondBlank = second == null || second.isBlank();
        if (!firstBlank && !secondBlank && !first.equals(second)) {
            throw new OutputValidationException(
                    ErrorCode.OUTPUT_VALIDATION_FAILED,
                    "Mismatched " + fieldName + " between Phase 7 and Phase 8 extraction results");
        }
        return !firstBlank ? first : second;
    }

    private <T> T resolveConsistentObject(T first, T second, String fieldName) {
        if (first != null && second != null && !first.equals(second)) {
            throw new OutputValidationException(
                    ErrorCode.OUTPUT_VALIDATION_FAILED,
                    "Mismatched " + fieldName + " between Phase 7 and Phase 8 extraction results");
        }
        return first != null ? first : second;
    }

    private ParsingStatus resolveParsingStatus(ParsingStatus first, ParsingStatus second) {
        if (first == ParsingStatus.PARTIAL_SUCCESS || second == ParsingStatus.PARTIAL_SUCCESS) {
            return ParsingStatus.PARTIAL_SUCCESS;
        }
        return first != null ? first : second;
    }

    private List<UnresolvedItem> buildUnresolvedItems(
            List<ExtractedParameter> unresolvedParams,
            List<BiddingCondition> unresolvedConditions) {
        List<UnresolvedItem> items = new ArrayList<>(unresolvedParams.size() + unresolvedConditions.size());
        for (ExtractedParameter param : unresolvedParams) {
            if (param == null) {
                throw new OutputValidationException(
                        ErrorCode.OUTPUT_VALIDATION_FAILED,
                        "Unresolved parameter entry must not be null");
            }
            items.add(UnresolvedItem.fromPumpParameter(param));
        }
        for (BiddingCondition condition : unresolvedConditions) {
            if (condition == null) {
                throw new OutputValidationException(
                        ErrorCode.OUTPUT_VALIDATION_FAILED,
                        "Unresolved condition entry must not be null");
            }
            items.add(UnresolvedItem.fromBiddingCondition(condition));
        }
        return List.copyOf(items);
    }

    private List<ExtractionWarning> mergeWarnings(List<String> pumpWarnings, List<String> biddingWarnings) {
        Map<String, String> mergedStages = new LinkedHashMap<>();
        if (pumpWarnings != null) {
            for (String warning : pumpWarnings) {
                if (hasText(warning)) {
                    mergedStages.putIfAbsent(warning.trim(), "PUMP_EXTRACTION");
                }
            }
        }
        if (biddingWarnings != null) {
            for (String warning : biddingWarnings) {
                if (!hasText(warning)) {
                    continue;
                }
                String normalized = warning.trim();
                String existing = mergedStages.get(normalized);
                if (existing == null) {
                    mergedStages.put(normalized, "BIDDING_EXTRACTION");
                } else if ("PUMP_EXTRACTION".equals(existing)) {
                    mergedStages.put(normalized, "DOCUMENT_PIPELINE");
                }
            }
        }
        List<ExtractionWarning> warnings = new ArrayList<>(mergedStages.size());
        mergedStages.forEach((message, stage) -> warnings.add(new ExtractionWarning(stage, message)));
        return List.copyOf(warnings);
    }

    private int countPumpConflicts(List<PumpRequirement> pumps) {
        int count = 0;
        for (PumpRequirement pump : pumps) {
            if (pump == null) {
                continue;
            }
            count += Stream.of(
                            pump.hydraulicParameters(),
                            pump.motorParameters(),
                            pump.materialSpecifications(),
                            pump.operatingConditions(),
                            pump.additionalRequirements())
                    .filter(Objects::nonNull)
                    .flatMap(Collection::stream)
                    .filter(Objects::nonNull)
                    .filter(p -> p.status() == ExtractionStatus.CONFLICTING)
                    .mapToInt(ignored -> 1)
                    .sum();
        }
        return count;
    }

    private int countBiddingConflicts(List<BiddingCondition> conditions) {
        int count = 0;
        for (BiddingCondition condition : conditions) {
            if (condition != null && condition.status() == ExtractionStatus.CONFLICTING) {
                count++;
            }
        }
        return count;
    }

    private void validatePumpRequirements(List<PumpRequirement> pumps, List<String> errors) {
        for (int i = 0; i < pumps.size(); i++) {
            PumpRequirement pump = pumps.get(i);
            String prefix = "pumpRequirements[" + i + "]";
            if (pump == null) {
                errors.add(prefix + " must not be null");
                continue;
            }
            if (!hasText(pump.pumpTag()) && !hasText(pump.description()) && !hasText(pump.pumpType())) {
                errors.add(prefix + " must preserve at least one pump identifier (tag, description, or pumpType)");
            }
            if (pump.sourceLocations() == null || pump.sourceLocations().isEmpty()) {
                errors.add(prefix + ".sourceLocations must preserve at least one source location");
            } else {
                for (SourceLocation source : pump.sourceLocations()) {
                    if (!isValidSourceLocation(source)) {
                        errors.add(prefix + ".sourceLocations contains invalid source location");
                        break;
                    }
                }
            }
            validateParameterGroup(prefix + ".hydraulicParameters", pump.hydraulicParameters(), errors);
            validateParameterGroup(prefix + ".motorParameters", pump.motorParameters(), errors);
            validateParameterGroup(prefix + ".materialSpecifications", pump.materialSpecifications(), errors);
            validateParameterGroup(prefix + ".operatingConditions", pump.operatingConditions(), errors);
            validateParameterGroup(prefix + ".additionalRequirements", pump.additionalRequirements(), errors);
        }
    }

    private void validateParameterGroup(
            String path, List<ExtractedParameter> params, List<String> errors) {
        if (params == null) {
            errors.add(path + " must not be null");
            return;
        }
        for (int i = 0; i < params.size(); i++) {
            ExtractedParameter param = params.get(i);
            String itemPath = path + "[" + i + "]";
            if (param == null) {
                errors.add(itemPath + " must not be null");
                continue;
            }
            if (param.parameterType() == null || !hasText(param.parameterName()) || param.status() == null) {
                errors.add(itemPath + " must preserve parameterType, parameterName, and status");
            }
            if (!isValidSourceLocation(param.source())) {
                errors.add(itemPath + ".source must preserve PDF or Excel source location");
            }
        }
    }

    private void validateBiddingConditions(List<BiddingCondition> conditions, List<String> errors) {
        for (int i = 0; i < conditions.size(); i++) {
            BiddingCondition condition = conditions.get(i);
            String prefix = "biddingConditions[" + i + "]";
            if (condition == null) {
                errors.add(prefix + " must not be null");
                continue;
            }
            if (condition.category() == null
                    || condition.conditionType() == null
                    || !hasText(condition.conditionName())
                    || !hasText(condition.originalText())
                    || condition.status() == null) {
                errors.add(prefix + " must preserve category, conditionType, conditionName, originalText, and status");
            }
            if (!isValidSourceLocation(condition.source())) {
                errors.add(prefix + ".source must preserve PDF or Excel source location");
            }
        }
    }

    private void validateUnresolvedItems(List<UnresolvedItem> items, List<String> errors) {
        for (int i = 0; i < items.size(); i++) {
            UnresolvedItem item = items.get(i);
            if (item != null && !isValidSourceLocation(item.source())) {
                errors.add("unresolvedItems[" + i + "].source must preserve PDF or Excel source location");
            }
        }
    }

    private boolean isValidSourceLocation(SourceLocation source) {
        if (source == null) {
            return false;
        }
        boolean validPdf = source.pageNumber() != null && source.pageNumber() >= 1;
        boolean validExcel = hasText(source.sheetName()) && source.rowNumber() != null && source.rowNumber() >= 1;
        return validPdf || validExcel;
    }

    private Map<BiddingConditionCategory, List<BiddingCondition>> safeImmutableCategoryMap(
            Map<BiddingConditionCategory, List<BiddingCondition>> input) {
        if (input == null || input.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<BiddingConditionCategory, List<BiddingCondition>> copy = new EnumMap<>(BiddingConditionCategory.class);
        input.forEach((category, list) -> {
            if (category != null) {
                copy.put(category, safeCopy(list));
            }
        });
        return Collections.unmodifiableMap(copy);
    }

    private <T> List<T> safeCopy(List<T> list) {
        if (list == null || list.isEmpty()) {
            return List.of();
        }
        return Collections.unmodifiableList(new ArrayList<>(list));
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
