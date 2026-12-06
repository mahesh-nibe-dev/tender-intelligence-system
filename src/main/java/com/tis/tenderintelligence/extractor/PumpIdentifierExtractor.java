package com.tis.tenderintelligence.extractor;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class PumpIdentifierExtractor {

    private static final Pattern PUMP_TAG_PATTERN = Pattern.compile(
            "(?<![\\p{L}\\p{N}])((?:P|PU)-[0-9]{1,4}[A-Z]?(?:/[A-Z])?"
                    + "|(?:P|PU)\\s+[0-9]{1,4}[A-Z]?(?:/[A-Z])?"
                    + "|(?i:Pump)\\s*(?:-|#|No\\.?\\s*)\\s*[0-9]{1,4}[A-Z]?(?:/[A-Z])?)(?![\\p{L}\\p{N}])");

    private static final Pattern PUMP_DESCRIPTION_LABEL = Pattern.compile(
            "(?i)^(?:pump\\s*(?:name|description)|equipment(?:\\s*name)?|tag\\s*description)\\s*[:=\\-]\\s*(.+)$");

    private static final Pattern PUMP_NAME_PHRASE = Pattern.compile(
            "\\b([A-Z][A-Za-z0-9\\-/]*(?:\\s+[A-Z][A-Za-z0-9\\-/]*){1,5}\\s+Pump)\\b");

    private static final Pattern PUMP_TYPE_LABEL = Pattern.compile(
            "(?i)^(?:pump\\s*type|type\\s*of\\s*pump|type)\\s*[:=\\-]\\s*(.+)$");

    private static final Pattern KNOWN_PUMP_TYPES = Pattern.compile(
            "(?i)\\b((?:Horizontal|Vertical)?\\s*(?:Centrifugal|Submersible|Multistage|Positive\\s+Displacement"
                    + "|End\\s+Suction|Split\\s+Case|Vertical\\s+Turbine|Slurry|Gear|Diaphragm|Screw|Metering|Booster)"
                    + "(?:\\s+Pump)?)\\b");

    private static final Pattern QUANTITY_PATTERN = Pattern.compile(
            "(?i)^(?:number\\s*of\\s*pumps|no\\.?\\s*of\\s*pumps|quantity|qty)\\s*[:=\\-]\\s*(.+)$");

    private static final Pattern DUTY_STANDBY_LABEL = Pattern.compile(
            "(?i)^(?:duty\\s*/\\s*standby|duty/stand-by|operation\\s*mode|configuration|arrangement)\\s*[:=\\-]\\s*(.+)$");

    private static final Pattern DUTY_STANDBY_INLINE = Pattern.compile(
            "(?i)\\b(\\d+\\s*(?:Working|Duty)\\s*[+/&]\\s*\\d+\\s*Stand\\s*-?\\s*by|Duty\\s*/\\s*Stand\\s*-?\\s*by)\\b");

    private static final Set<String> NON_NAME_PHRASES = Set.of(
            "number of pumps", "no. of pumps", "type of pump", "pump specification",
            "pump specifications", "pump schedule", "pump requirement", "pump requirements",
            "pump data", "pump datasheet");

    public List<String> extractTags(String line) {
        if (line == null || line.isBlank()) {
            return List.of();
        }
        Set<String> tags = new LinkedHashSet<>();
        Matcher matcher = PUMP_TAG_PATTERN.matcher(line);
        while (matcher.find()) {
            tags.add(matcher.group(1).trim().replaceAll("\\s+", " "));
        }
        return List.copyOf(tags);
    }

    public Optional<String> extractDescription(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }
        Matcher labelMatcher = PUMP_DESCRIPTION_LABEL.matcher(line.trim());
        if (labelMatcher.matches()) {
            String value = labelMatcher.group(1).trim();
            return value.isEmpty() ? Optional.empty() : Optional.of(value);
        }

        Matcher phraseMatcher = PUMP_NAME_PHRASE.matcher(line);
        while (phraseMatcher.find()) {
            String candidate = phraseMatcher.group(1).trim();
            if (!NON_NAME_PHRASES.contains(candidate.toLowerCase())) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    public Optional<String> extractPumpType(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }
        Matcher labelMatcher = PUMP_TYPE_LABEL.matcher(line.trim());
        if (labelMatcher.matches()) {
            String value = labelMatcher.group(1).trim();
            return value.isEmpty() ? Optional.empty() : Optional.of(value);
        }
        Matcher typeMatcher = KNOWN_PUMP_TYPES.matcher(line);
        if (typeMatcher.find()) {
            return Optional.of(typeMatcher.group(1).trim().replaceAll("\\s+", " "));
        }
        return Optional.empty();
    }

    public Optional<String> extractQuantity(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }
        Matcher matcher = QUANTITY_PATTERN.matcher(line.trim());
        if (matcher.matches()) {
            String value = matcher.group(1).trim();
            return value.isEmpty() ? Optional.empty() : Optional.of(value);
        }
        return Optional.empty();
    }

    public Optional<String> extractDutyStandby(String line) {
        if (line == null || line.isBlank()) {
            return Optional.empty();
        }
        Matcher labelMatcher = DUTY_STANDBY_LABEL.matcher(line.trim());
        if (labelMatcher.matches()) {
            String value = labelMatcher.group(1).trim();
            return value.isEmpty() ? Optional.empty() : Optional.of(value);
        }
        Matcher inlineMatcher = DUTY_STANDBY_INLINE.matcher(line);
        if (inlineMatcher.find()) {
            return Optional.of(inlineMatcher.group(1).trim());
        }
        return Optional.empty();
    }

    public List<String> splitClauses(String line) {
        if (line == null || line.isBlank()) {
            return List.of();
        }
        String[] parts = line.split("\\s*[;|]\\s*|,(?=\\s+[A-Za-z])");
        List<String> clauses = new ArrayList<>(parts.length);
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                clauses.add(trimmed);
            }
        }
        return List.copyOf(clauses);
    }
}
