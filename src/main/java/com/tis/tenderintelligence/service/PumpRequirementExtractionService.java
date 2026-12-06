package com.tis.tenderintelligence.service;

import com.tis.tenderintelligence.extractor.PumpIdentifierExtractor;
import com.tis.tenderintelligence.extractor.PumpParameterExtractor;
import com.tis.tenderintelligence.model.ExtractedParameter;
import com.tis.tenderintelligence.model.ExtractionStatus;
import com.tis.tenderintelligence.model.NormalizedDocument;
import com.tis.tenderintelligence.model.NormalizedTextBlock;
import com.tis.tenderintelligence.model.PumpExtractionResult;
import com.tis.tenderintelligence.model.PumpParameterType;
import com.tis.tenderintelligence.model.PumpRequirement;
import com.tis.tenderintelligence.model.SourceLocation;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PumpRequirementExtractionService {

    private static final Logger log = LoggerFactory.getLogger(PumpRequirementExtractionService.class);

    private static final Pattern LEADING_TAG_STRIPPER = Pattern.compile(
            "^((?:P|PU)-[0-9]{1,4}[A-Z]?(?:/[A-Z])?"
                    + "|(?:P|PU)\\s+[0-9]{1,4}[A-Z]?(?:/[A-Z])?"
                    + "|(?i:Pump)\\s*(?:-|#|No\\.?\\s*)\\s*[0-9]{1,4}[A-Z]?(?:/[A-Z])?)\\s*[:\\-–—]?\\s*(.*)$");

    private final PumpIdentifierExtractor identifierExtractor;
    private final PumpParameterExtractor parameterExtractor;

    public PumpRequirementExtractionService(
            PumpIdentifierExtractor identifierExtractor,
            PumpParameterExtractor parameterExtractor) {
        this.identifierExtractor = identifierExtractor;
        this.parameterExtractor = parameterExtractor;
    }

    public PumpExtractionResult extract(NormalizedDocument normalizedDocument) {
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

        Map<String, PumpAccumulator> pumpsByKey = new LinkedHashMap<>();
        List<ExtractedParameter> unresolvedParameters = new ArrayList<>();
        ExtractionContext context = new ExtractionContext();

        List<LogicalLine> logicalLines = buildLogicalLines(blocks);
        for (LogicalLine line : logicalLines) {
            processLogicalLine(line, context, pumpsByKey, unresolvedParameters, warnings);
        }

        List<PumpRequirement> pumps = pumpsByKey.values().stream()
                .map(acc -> acc.toPumpRequirement(warnings))
                .toList();

        log.info("Extracted pump requirements format={} pumps={} unresolved={} warnings={}",
                normalizedDocument.documentFormat(),
                pumps.size(),
                unresolvedParameters.size(),
                warnings.size());

        return new PumpExtractionResult(
                normalizedDocument.documentName(),
                normalizedDocument.documentFormat(),
                normalizedDocument.parsingStatus(),
                pumps,
                List.copyOf(unresolvedParameters),
                List.copyOf(warnings)
        );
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
                String[] rawLines = current.normalizedText().split("\n");
                for (String rawLine : rawLines) {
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

            if (i + 1 < rowBlocks.size() && parameterExtractor.isKnownParameterLabel(cellText)) {
                NormalizedTextBlock valueCell = rowBlocks.get(i + 1);
                String combined = cellText + ": " + valueCell.normalizedText().trim();
                result.add(new LogicalLine(combined, valueCell.source()));
                i += 2;
                continue;
            }

            result.add(new LogicalLine(cellText, cell.source()));
            i++;
        }
        return result;
    }

    private void processLogicalLine(
            LogicalLine logicalLine,
            ExtractionContext context,
            Map<String, PumpAccumulator> pumpsByKey,
            List<ExtractedParameter> unresolvedParameters,
            List<String> warnings) {

        String lineText = logicalLine.text();
        SourceLocation source = logicalLine.source();
        List<String> tags = identifierExtractor.extractTags(lineText);

        if (tags.size() > 1) {
            for (String tag : tags) {
                PumpAccumulator acc = pumpsByKey.computeIfAbsent(
                        tagKey(tag), ignored -> new PumpAccumulator(tag));
                acc.addSource(source);
            }
            context.activePumpKey = null;
            context.ambiguousMultiPumpContext = true;
            return;
        }

        String processingText = lineText;
        if (tags.size() == 1) {
            String tag = tags.get(0);
            String key = tagKey(tag);
            PumpAccumulator acc = pumpsByKey.computeIfAbsent(key, ignored -> new PumpAccumulator(tag));
            acc.addSource(source);
            context.activePumpKey = key;
            context.ambiguousMultiPumpContext = false;
            processingText = stripLeadingTag(lineText, tag);
        }

        if (processingText.isEmpty()) {
            return;
        }

        for (String clause : identifierExtractor.splitClauses(processingText)) {
            processClause(clause, source, context, pumpsByKey, unresolvedParameters, warnings);
        }
    }

    private void processClause(
            String clause,
            SourceLocation source,
            ExtractionContext context,
            Map<String, PumpAccumulator> pumpsByKey,
            List<ExtractedParameter> unresolvedParameters,
            List<String> warnings) {

        Optional<String> description = identifierExtractor.extractDescription(clause);
        Optional<String> pumpType = identifierExtractor.extractPumpType(clause);
        Optional<String> quantity = identifierExtractor.extractQuantity(clause);
        Optional<String> dutyStandby = identifierExtractor.extractDutyStandby(clause);

        if (context.activePumpKey == null && !context.ambiguousMultiPumpContext) {
            if (description.isPresent()) {
                String key = "DESC:" + description.get().toLowerCase(Locale.ROOT);
                PumpAccumulator acc = pumpsByKey.computeIfAbsent(key, ignored -> new PumpAccumulator(null));
                acc.setDescriptionIfAbsent(description.get());
                acc.addSource(source);
                context.activePumpKey = key;
            } else if (pumpType.isPresent() && clause.toLowerCase(Locale.ROOT).contains("pump")) {
                String key = "TYPE:" + pumpType.get().toLowerCase(Locale.ROOT);
                PumpAccumulator acc = pumpsByKey.computeIfAbsent(key, ignored -> new PumpAccumulator(null));
                acc.setPumpTypeIfAbsent(pumpType.get());
                acc.addSource(source);
                context.activePumpKey = key;
            }
        }

        PumpAccumulator activePump = context.activePumpKey == null ? null : pumpsByKey.get(context.activePumpKey);

        if (activePump != null) {
            description.ifPresent(activePump::setDescriptionIfAbsent);
            pumpType.ifPresent(activePump::setPumpTypeIfAbsent);
            quantity.ifPresent(activePump::setQuantityIfAbsent);
            dutyStandby.ifPresent(activePump::setDutyStandbyIfAbsent);

            boolean metadataAssigned = description.isPresent() || pumpType.isPresent()
                    || quantity.isPresent() || dutyStandby.isPresent();
            if (metadataAssigned) {
                activePump.addSource(source);
            }
        }

        List<ExtractedParameter> parameters = parameterExtractor.extractFromClause(clause, source);
        if (parameters.isEmpty()) {
            return;
        }

        if (activePump == null) {
            String reason = context.ambiguousMultiPumpContext
                    ? "Parameter appeared in multi-pump context without an explicit pump association"
                    : "No pump identifier established before parameter";
            for (ExtractedParameter param : parameters) {
                unresolvedParameters.add(param.asAmbiguous(reason));
            }
            warnings.add("Unresolved ambiguous parameter (" + parameters.get(0).parameterName() + "): " + reason);
            return;
        }

        for (ExtractedParameter param : parameters) {
            activePump.addParameter(param);
        }
    }

    private String stripLeadingTag(String lineText, String tag) {
        Matcher matcher = LEADING_TAG_STRIPPER.matcher(lineText);
        if (matcher.matches()) {
            return matcher.group(2).trim();
        }
        return lineText.replace(tag, "").replaceFirst("^\\s*[:\\-–—]+\\s*", "").trim();
    }

    private String tagKey(String tag) {
        return "TAG:" + tag.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isExcelBlock(SourceLocation source) {
        return source != null && source.sheetName() != null && source.rowNumber() != null;
    }

    private boolean isSameExcelRow(SourceLocation first, SourceLocation second) {
        return second != null
                && first.sheetName().equals(second.sheetName())
                && first.rowNumber().equals(second.rowNumber());
    }

    private record LogicalLine(String text, SourceLocation source) {
    }

    private static final class ExtractionContext {
        private String activePumpKey;
        private boolean ambiguousMultiPumpContext;
    }

    private static final class PumpAccumulator {
        private final String pumpTag;
        private String description;
        private String pumpType;
        private String quantity;
        private String dutyStandby;
        private final Map<String, List<ExtractedParameter>> groupedParams = new LinkedHashMap<>();
        private final Set<SourceLocation> sources = new LinkedHashSet<>();

        private PumpAccumulator(String pumpTag) {
            this.pumpTag = pumpTag;
        }

        private void setDescriptionIfAbsent(String description) {
            if (this.description == null && description != null && !description.isBlank()) {
                this.description = description;
            }
        }

        private void setPumpTypeIfAbsent(String pumpType) {
            if (this.pumpType == null && pumpType != null && !pumpType.isBlank()) {
                this.pumpType = pumpType;
            }
        }

        private void setQuantityIfAbsent(String quantity) {
            if (this.quantity == null && quantity != null && !quantity.isBlank()) {
                this.quantity = quantity;
            }
        }

        private void setDutyStandbyIfAbsent(String dutyStandby) {
            if (this.dutyStandby == null && dutyStandby != null && !dutyStandby.isBlank()) {
                this.dutyStandby = dutyStandby;
            }
        }

        private void addSource(SourceLocation source) {
            if (source != null) {
                sources.add(source);
            }
        }

        private void addParameter(ExtractedParameter param) {
            addSource(param.source());
            String bucketKey = paramBucketKey(param);
            List<ExtractedParameter> list = groupedParams.computeIfAbsent(bucketKey, ignored -> new ArrayList<>());
            boolean alreadySameValue = list.stream()
                    .anyMatch(existing -> existing.rawValue().equalsIgnoreCase(param.rawValue()));
            if (!alreadySameValue) {
                list.add(param);
            }
        }

        private String paramBucketKey(ExtractedParameter param) {
            PumpParameterType type = param.parameterType();
            if (type == PumpParameterType.ADDITIONAL_TECHNICAL_SPEC
                    || type == PumpParameterType.MATERIAL_UNASSIGNED
                    || type == PumpParameterType.OPERATING_CONDITION_OTHER) {
                return type.name() + ":" + param.parameterName().toLowerCase(Locale.ROOT);
            }
            return type.name();
        }

        private PumpRequirement toPumpRequirement(List<String> warnings) {
            List<ExtractedParameter> hydraulics = new ArrayList<>();
            List<ExtractedParameter> motors = new ArrayList<>();
            List<ExtractedParameter> materials = new ArrayList<>();
            List<ExtractedParameter> operating = new ArrayList<>();
            List<ExtractedParameter> additional = new ArrayList<>();

            for (List<ExtractedParameter> candidates : groupedParams.values()) {
                ExtractedParameter resolved = resolveCandidates(candidates, warnings);
                categorize(resolved, hydraulics, motors, materials, operating, additional);
            }

            List<String> missingCore = computeMissingCoreFields(hydraulics, motors, operating);

            return new PumpRequirement(
                    pumpTag,
                    description,
                    pumpType,
                    quantity,
                    dutyStandby,
                    List.copyOf(hydraulics),
                    List.copyOf(motors),
                    List.copyOf(materials),
                    List.copyOf(operating),
                    List.copyOf(additional),
                    missingCore,
                    List.copyOf(sources)
            );
        }

        private ExtractedParameter resolveCandidates(List<ExtractedParameter> candidates, List<String> warnings) {
            if (candidates.size() == 1) {
                return candidates.get(0);
            }
            ExtractedParameter primary = candidates.get(0);
            String label = pumpTag != null ? pumpTag : (description != null ? description : "Pump");
            warnings.add("Conflicting values detected for " + label + " - " + primary.parameterName());
            return new ExtractedParameter(
                    primary.parameterType(),
                    primary.parameterName(),
                    primary.rawValue(),
                    primary.numericValue(),
                    primary.unit(),
                    ExtractionStatus.CONFLICTING,
                    primary.source(),
                    List.copyOf(candidates),
                    "Conflicting values extracted across document locations"
            );
        }

        private void categorize(
                ExtractedParameter param,
                List<ExtractedParameter> hydraulics,
                List<ExtractedParameter> motors,
                List<ExtractedParameter> materials,
                List<ExtractedParameter> operating,
                List<ExtractedParameter> additional) {
            switch (param.parameterType()) {
                case FLOW_RATE, HEAD, DISCHARGE_PRESSURE, SUCTION_PRESSURE, DIFFERENTIAL_PRESSURE, PRESSURE ->
                        hydraulics.add(param);
                case MOTOR_POWER, MOTOR_VOLTAGE, FREQUENCY, ROTATIONAL_SPEED, MOTOR_PHASE ->
                        motors.add(param);
                case MATERIAL_CASING, MATERIAL_IMPELLER, MATERIAL_SHAFT, MATERIAL_MECHANICAL_SEAL, MATERIAL_UNASSIGNED ->
                        materials.add(param);
                case FLUID_HANDLED, OPERATING_TEMPERATURE, VISCOSITY, SPECIFIC_GRAVITY, NPSHA, SOLIDS_CONTENT, PH,
                     OPERATING_CONDITION_OTHER -> operating.add(param);
                default -> additional.add(param);
            }
        }

        private List<String> computeMissingCoreFields(
                List<ExtractedParameter> hydraulics,
                List<ExtractedParameter> motors,
                List<ExtractedParameter> operating) {
            List<String> missing = new ArrayList<>();
            if (pumpType == null) {
                missing.add("pumpType");
            }
            if (hydraulics.stream().noneMatch(p -> p.parameterType() == PumpParameterType.FLOW_RATE)) {
                missing.add("flowRate");
            }
            if (hydraulics.stream().noneMatch(p -> p.parameterType() == PumpParameterType.HEAD)) {
                missing.add("head");
            }
            if (motors.stream().noneMatch(p -> p.parameterType() == PumpParameterType.MOTOR_POWER)) {
                missing.add("motorPower");
            }
            if (operating.isEmpty()) {
                missing.add("operatingConditions");
            }
            return List.copyOf(missing);
        }
    }
}
