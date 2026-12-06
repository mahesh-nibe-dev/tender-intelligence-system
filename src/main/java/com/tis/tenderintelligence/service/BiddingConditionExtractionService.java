package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.extractor.BiddingConditionExtractor;
import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionCategory;
import com.tis.tenderintelligence.model.BiddingConditionExtractionResult;
import com.tis.tenderintelligence.model.BiddingConditionType;
import com.tis.tenderintelligence.model.ExtractionStatus;
import com.tis.tenderintelligence.model.NormalizedDocument;
import com.tis.tenderintelligence.model.NormalizedTextBlock;
import com.tis.tenderintelligence.model.SourceLocation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Coordinates deterministic bidding condition extraction from {@link NormalizedDocument},
 * handling section context, Excel row-cell label pairing, conservative deduplication,
 * conflict detection, ambiguity isolation, missing-category reporting, and provenance retention.
 */
@Service
public class BiddingConditionExtractionService {

    private static final Logger log = LoggerFactory.getLogger(BiddingConditionExtractionService.class);

    private static final List<BiddingConditionCategory> CORE_CATEGORIES = List.of(
            BiddingConditionCategory.BID_SECURITY,
            BiddingConditionCategory.FINANCIAL_ELIGIBILITY,
            BiddingConditionCategory.EXPERIENCE_QUALIFICATION,
            BiddingConditionCategory.TECHNICAL_STATUTORY_ELIGIBILITY,
            BiddingConditionCategory.SUBMISSION_DEADLINE,
            BiddingConditionCategory.COMMERCIAL_CONDITIONS,
            BiddingConditionCategory.CONTRACTUAL_CONDITIONS
    );

    private final BiddingConditionExtractor conditionExtractor;

    public BiddingConditionExtractionService(BiddingConditionExtractor conditionExtractor) {
        this.conditionExtractor = conditionExtractor;
    }

    public BiddingConditionExtractionResult extract(NormalizedDocument normalizedDocument) {
        if (normalizedDocument == null) {
            throw new IllegalArgumentException("NormalizedDocument must not be null");
        }

        List<NormalizedTextBlock> blocks = normalizedDocument.content() == null
                ? List.of()
                : normalizedDocument.content();

        List<String> warnings = new ArrayList<>();
        if (normalizedDocument.warnings() != null) {
            warnings.addAll(normalizedDocument.warnings());
        }

        Map<String, List<BiddingCondition>> groupedCandidates = new LinkedHashMap<>();
        List<BiddingCondition> unresolvedConditions = new ArrayList<>();
        String activeSection = null;

        for (LogicalLine line : buildLogicalLines(blocks)) {
            if (conditionExtractor.isSectionHeader(line.text())) {
                activeSection = line.text();
                continue;
            }
            for (String clause : conditionExtractor.splitClauses(line.text())) {
                List<BiddingCondition> extracted = conditionExtractor.extractFromClause(
                        clause, line.source(), activeSection);
                for (BiddingCondition condition : extracted) {
                    if (condition.conditionType() == BiddingConditionType.UNCLASSIFIED) {
                        unresolvedConditions.add(condition);
                        warnings.add("Unclassified bidding obligation preserved at " + formatLocation(condition.source()));
                    } else {
                        String bucketKey = bucketKeyFor(condition);
                        addCandidate(groupedCandidates, bucketKey, condition);
                    }
                }
            }
        }

        List<BiddingCondition> resolvedConditions = new ArrayList<>();
        for (List<BiddingCondition> candidates : groupedCandidates.values()) {
            resolvedConditions.add(resolveCandidates(candidates, warnings));
        }

        Map<BiddingConditionCategory, List<BiddingCondition>> byCategory = groupByCategory(resolvedConditions);
        List<String> missingCategories = computeMissingCategories(byCategory);

        log.info("Extracted bidding conditions format={} conditions={} unresolved={} missingCategories={} warnings={}",
                normalizedDocument.documentFormat(),
                resolvedConditions.size(),
                unresolvedConditions.size(),
                missingCategories.size(),
                warnings.size());

        return new BiddingConditionExtractionResult(
                normalizedDocument.documentName(),
                normalizedDocument.documentFormat(),
                normalizedDocument.parsingStatus(),
                List.copyOf(resolvedConditions),
                byCategory,
                List.copyOf(unresolvedConditions),
                missingCategories,
                List.copyOf(warnings)
        );
    }

    private String bucketKeyFor(BiddingCondition condition) {
        BiddingConditionType type = condition.conditionType();
        String scopeToken = effectiveScopeToken(condition);
        if (type.singleValued()) {
            return scopeToken == null ? type.name() : type.name() + ":" + scopeToken;
        }
        String normalizedValue = normalizeComparisonValue(condition);
        String scope = type == BiddingConditionType.OTHER_CONDITION || type == BiddingConditionType.DOCUMENT_SUBMISSION
                ? ":" + condition.originalText().toLowerCase(Locale.ROOT).trim()
                : (normalizedValue != null ? ":" + normalizedValue : ":" + condition.originalText().toLowerCase(Locale.ROOT));
        return scopeToken == null ? type.name() + scope : type.name() + scope + ":" + scopeToken;
    }

    private void addCandidate(
            Map<String, List<BiddingCondition>> groupedCandidates,
            String bucketKey,
            BiddingCondition candidate) {
        List<BiddingCondition> list = groupedCandidates.computeIfAbsent(bucketKey, ignored -> new ArrayList<>());
        boolean duplicate = list.stream().anyMatch(existing -> isEquivalentCondition(existing, candidate));
        if (!duplicate) {
            list.add(candidate);
        }
    }

    private boolean isEquivalentCondition(BiddingCondition first, BiddingCondition second) {
        if (first.conditionType() != second.conditionType()) {
            return false;
        }
        String firstKey = normalizeComparisonValue(first);
        String secondKey = normalizeComparisonValue(second);
        if (firstKey == null && secondKey == null) {
            return first.originalText().trim().equalsIgnoreCase(second.originalText().trim());
        }
        if (firstKey == null || secondKey == null) {
            return false;
        }
        return firstKey.equals(secondKey) && !hasDistinctScopeQualifier(first, second);
    }

    private boolean hasDistinctScopeQualifier(BiddingCondition first, BiddingCondition second) {
        String firstScope = effectiveScopeToken(first);
        String secondScope = effectiveScopeToken(second);
        return firstScope != null && secondScope != null && !firstScope.equals(secondScope);
    }

    private String effectiveScopeToken(BiddingCondition condition) {
        String scopeToken = condition.context() == null ? null : extractScopeToken(condition.context());
        return scopeToken != null ? scopeToken : extractScopeToken(condition.originalText());
    }

    private String extractScopeToken(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String marker : List.of("lot ", "package ", "schedule ")) {
            int idx = lower.indexOf(marker);
            if (idx >= 0) {
                int idStart = idx + marker.length();
                int idEnd = idStart;
                while (idEnd < lower.length()
                        && (Character.isLetterOrDigit(lower.charAt(idEnd)) || lower.charAt(idEnd) == '-')) {
                    idEnd++;
                }
                if (idEnd > idStart) {
                    return lower.substring(idx, idEnd);
                }
            }
        }
        return null;
    }

    private String normalizeComparisonValue(BiddingCondition condition) {
        if (condition.extractedValue() == null || condition.extractedValue().isBlank()) {
            return null;
        }
        String compactValue = condition.extractedValue().replace(",", "").replaceAll("\\s+", " ").trim()
                .toLowerCase(Locale.ROOT);
        String compactUnit = condition.unit() == null
                ? ""
                : "|" + condition.unit().replace(".", "").replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
        return compactValue + compactUnit;
    }

    private BiddingCondition resolveCandidates(List<BiddingCondition> candidates, List<String> warnings) {
        if (candidates.size() == 1) {
            return candidates.get(0);
        }

        // Ignore unvalued/narrative mentions when comparing concrete extracted values for conflicts.
        List<BiddingCondition> valuedCandidates = candidates.stream()
                .filter(c -> c.extractedValue() != null && !c.extractedValue().isBlank())
                .toList();
        if (valuedCandidates.size() <= 1) {
            return valuedCandidates.isEmpty() ? candidates.get(0) : valuedCandidates.get(0);
        }

        BiddingCondition primary = valuedCandidates.get(0);
        warnings.add("Conflicting values detected for " + primary.conditionName()
                + " across " + valuedCandidates.size() + " document locations");

        return new BiddingCondition(
                primary.category(),
                primary.conditionType(),
                primary.conditionName(),
                primary.originalText(),
                primary.extractedValue(),
                primary.unit(),
                ExtractionStatus.CONFLICTING,
                primary.source(),
                primary.context(),
                List.copyOf(valuedCandidates),
                "Conflicting values extracted across document locations"
        );
    }

    private Map<BiddingConditionCategory, List<BiddingCondition>> groupByCategory(List<BiddingCondition> conditions) {
        Map<BiddingConditionCategory, List<BiddingCondition>> grouped = new EnumMap<>(BiddingConditionCategory.class);
        for (BiddingCondition condition : conditions) {
            grouped.computeIfAbsent(condition.category(), ignored -> new ArrayList<>()).add(condition);
        }
        Map<BiddingConditionCategory, List<BiddingCondition>> immutable = new EnumMap<>(BiddingConditionCategory.class);
        grouped.forEach((category, list) -> immutable.put(category, List.copyOf(list)));
        return Collections.unmodifiableMap(immutable);
    }

    private List<String> computeMissingCategories(Map<BiddingConditionCategory, List<BiddingCondition>> byCategory) {
        List<String> missing = new ArrayList<>();
        for (BiddingConditionCategory category : CORE_CATEGORIES) {
            List<BiddingCondition> items = byCategory.get(category);
            if (items == null || items.isEmpty()) {
                missing.add(category.name());
            }
        }
        return List.copyOf(missing);
    }

    private List<LogicalLine> buildLogicalLines(List<NormalizedTextBlock> blocks) {
        List<LogicalLine> lines = new ArrayList<>();
        int index = 0;

        while (index < blocks.size()) {
            NormalizedTextBlock current = blocks.get(index);
            if (current == null || current.normalizedText() == null || current.normalizedText().isBlank()) {
                index++;
                continue;
            }

            SourceLocation source = current.source();
            if (isExcelBlock(source)) {
                List<NormalizedTextBlock> rowBlocks = new ArrayList<>();
                rowBlocks.add(current);
                int next = index + 1;
                while (next < blocks.size()) {
                    NormalizedTextBlock candidate = blocks.get(next);
                    if (candidate != null && isSameExcelRow(source, candidate.source())) {
                        if (candidate.normalizedText() != null && !candidate.normalizedText().isBlank()) {
                            rowBlocks.add(candidate);
                        }
                        next++;
                    } else {
                        break;
                    }
                }
                lines.addAll(buildExcelRowLines(rowBlocks));
                index = next;
            } else {
                for (String rawLine : current.normalizedText().split("\n")) {
                    String trimmed = rawLine.trim();
                    if (!trimmed.isEmpty()) {
                        lines.add(new LogicalLine(trimmed, source));
                    }
                }
                index++;
            }
        }
        return lines;
    }

    private List<LogicalLine> buildExcelRowLines(List<NormalizedTextBlock> rowBlocks) {
        List<LogicalLine> result = new ArrayList<>();
        int i = 0;
        while (i < rowBlocks.size()) {
            NormalizedTextBlock cell = rowBlocks.get(i);
            String cellText = cell.normalizedText().trim();

            if (i + 1 < rowBlocks.size() && conditionExtractor.isKnownConditionLabel(cellText)) {
                NormalizedTextBlock valueCell = rowBlocks.get(i + 1);
                String combined = cellText.endsWith(":")
                        ? cellText + " " + valueCell.normalizedText().trim()
                        : cellText + ": " + valueCell.normalizedText().trim();
                result.add(new LogicalLine(combined, valueCell.source()));
                i += 2;
                continue;
            }

            result.add(new LogicalLine(cellText, cell.source()));
            i++;
        }
        return result;
    }

    private boolean isExcelBlock(SourceLocation source) {
        return source != null && source.sheetName() != null && source.rowNumber() != null;
    }

    private boolean isSameExcelRow(SourceLocation first, SourceLocation second) {
        return second != null
                && first.sheetName().equals(second.sheetName())
                && first.rowNumber().equals(second.rowNumber());
    }

    private String formatLocation(SourceLocation source) {
        if (source == null) {
            return "unknown source";
        }
        if (source.sheetName() != null) {
            return source.sheetName() + "!" + (source.cellReference() != null ? source.cellReference() : source.rowNumber());
        }
        if (source.pageNumber() != null) {
            return "page " + source.pageNumber();
        }
        return "document";
    }

    private record LogicalLine(String text, SourceLocation source) {
    }
}
