package com.tis.tenderintelligence.extractor;

import com.tis.tenderintelligence.model.ExtractedParameter;
import com.tis.tenderintelligence.model.PumpParameterType;
import com.tis.tenderintelligence.model.SourceLocation;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class PumpParameterExtractor {

    private static final String NUM_RANGE =
            "(-?\\d+(?:,\\d{3})*(?:\\.\\d+)?(?:\\s*(?:-|–|\\bto\\b)\\s*-?\\d+(?:,\\d{3})*(?:\\.\\d+)?)?)";

    private static final Pattern TECHNICAL_IDENTIFIER_ONLY = Pattern.compile(
            "(?i)^(?:API\\s+\\d+|ISO\\s+5199|ANSI\\s+B73\\.1|IP\\d{2}|\\d{2,4}V/\\d{2,3}Hz)$");

    private static final Pattern FLOW_LABELED = Pattern.compile(
            "(?i)^(?:flow\\s*rate|rated\\s*flow|discharge\\s*flow|capacity|flow)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(m³/h|m3/h|GPM|L/s|l/s|L/min|lpm|m³/s|m3/s)(?![\\p{L}\\p{N}])");
    private static final Pattern FLOW_UNLABELED = Pattern.compile(
            "(?i)(?<![\\p{L}\\p{N}/-])" + NUM_RANGE + "\\s*(m³/h|GPM|L/s|L/min)(?![\\p{L}\\p{N}])");

    private static final Pattern HEAD_PATTERN = Pattern.compile(
            "(?i)^(?:total\\s*dynamic\\s*head|differential\\s*head|rated\\s*head|total\\s*head|tdh|head)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(m|meters?|ft|feet)(?![\\p{L}\\p{N}])");

    private static final Pattern DISCHARGE_PRESSURE_PATTERN = Pattern.compile(
            "(?i)^(?:discharge\\s*pressure|outlet\\s*pressure)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(bar\\(g\\)|barg|bar|PSI|psi|psig|kPa|MPa|kg/cm²|kg/cm2)(?![\\p{L}\\p{N}])");
    private static final Pattern SUCTION_PRESSURE_PATTERN = Pattern.compile(
            "(?i)^(?:suction\\s*pressure|inlet\\s*pressure)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(bar\\(g\\)|barg|bar|PSI|psi|psig|kPa|MPa|kg/cm²|kg/cm2)(?![\\p{L}\\p{N}])");
    private static final Pattern DIFF_PRESSURE_PATTERN = Pattern.compile(
            "(?i)^(?:differential\\s*pressure|delta\\s*p|ΔP)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(bar\\(g\\)|barg|bar|PSI|psi|psig|kPa|MPa|kg/cm²|kg/cm2)(?![\\p{L}\\p{N}])");
    private static final Pattern GENERIC_PRESSURE_PATTERN = Pattern.compile(
            "(?i)^(?:design\\s*pressure|operating\\s*pressure|working\\s*pressure|max(?:imum)?\\s*pressure|test\\s*pressure|pressure)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(bar\\(g\\)|barg|bar|PSI|psi|psig|kPa|MPa|kg/cm²|kg/cm2)(?![\\p{L}\\p{N}])");

    private static final Pattern MOTOR_POWER_LABELED = Pattern.compile(
            "(?i)^(?:motor\\s*power|rated\\s*power|shaft\\s*power|absorbed\\s*power|drive\\s*power|power)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(kW|HP|MW|W)(?![\\p{L}\\p{N}])");
    private static final Pattern MOTOR_POWER_UNLABELED = Pattern.compile(
            "(?i)(?<![\\p{L}\\p{N}/-])" + NUM_RANGE + "\\s*(kW|HP)(?![\\p{L}\\p{N}])");

    private static final Pattern VOLTAGE_PATTERN = Pattern.compile(
            "(?i)^(?:motor\\s*voltage|supply\\s*voltage|voltage)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(kV|V)(?![\\p{L}\\p{N}/])");
    private static final Pattern FREQUENCY_PATTERN = Pattern.compile(
            "(?i)^(?:frequency|freq)\\s*[:=\\-]?\\s*" + NUM_RANGE + "\\s*(Hz)(?![\\p{L}\\p{N}])");
    private static final Pattern SPEED_PATTERN = Pattern.compile(
            "(?i)^(?:rotational\\s*speed|motor\\s*speed|rated\\s*speed|speed)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(rpm)(?![\\p{L}\\p{N}])");
    private static final Pattern SPEED_UNLABELED = Pattern.compile(
            "(?i)(?<![\\p{L}\\p{N}/-])" + NUM_RANGE + "\\s*(rpm)(?![\\p{L}\\p{N}])");
    private static final Pattern PHASE_PATTERN = Pattern.compile(
            "(?i)(?:(?:motor\\s*)?phase\\s*[:=\\-]\\s*)?\\b((?:3|three|1|single)[-\\s]?phase|[13]Ph)\\b");

    private static final Pattern MATERIAL_COMPONENT_PATTERN = Pattern.compile(
            "(?i)^(casing|pump\\s*casing|volute|impeller|shaft|mechanical\\s*seal|shaft\\s*seal|seal)\\s*[:=\\-]\\s*(.+)$");
    private static final Pattern MATERIAL_UNASSIGNED_LABEL = Pattern.compile(
            "(?i)^(?:material(?:\\s*specifications?)?|construction\\s*material|wetted\\s*parts)\\s*[:=\\-]\\s*(.+)$");
    private static final Pattern STANDALONE_MATERIAL_TOKEN = Pattern.compile(
            "(?i)\\b(SS\\s*316L|SS\\s*316|SS\\s*304L?|SS\\s*410|CF8M|CF8|Duplex\\s+Stainless\\s+Steel|Super\\s+Duplex"
                    + "|Carbon\\s+Steel|Cast\\s+Iron|Ductile\\s+Iron|Bronze|Silicon\\s+Carbide|SiC/SiC|Hastelloy)\\b");

    private static final Pattern FLUID_PATTERN = Pattern.compile(
            "(?i)^(?:fluid(?:\\s*handled)?|pumped\\s*liquid|liquid(?:\\s*handled)?|medium|service\\s*fluid)\\s*[:=\\-]\\s*(.+)$");
    private static final Pattern TEMPERATURE_PATTERN = Pattern.compile(
            "(?i)^(?:operating\\s*temp(?:erature)?|fluid\\s*temp(?:erature)?|design\\s*temp(?:erature)?|temp(?:erature)?)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(°C|°F|K)(?![\\p{L}\\p{N}])");
    private static final Pattern TEMPERATURE_UNLABELED = Pattern.compile(
            "(?<![\\p{L}\\p{N}/])" + NUM_RANGE + "\\s*(°C|°F)(?![\\p{L}\\p{N}])");
    private static final Pattern VISCOSITY_PATTERN = Pattern.compile(
            "(?i)^(?:kinematic\\s*viscosity|dynamic\\s*viscosity|viscosity)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(cP|mPa·s|mPa\\.s|cSt|mm²/s|mm2/s)?(?![\\p{L}\\p{N}])");
    private static final Pattern SPECIFIC_GRAVITY_PATTERN = Pattern.compile(
            "(?i)^(?:specific\\s*gravity|relative\\s*density|sg|density)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(kg/m³|kg/m3|g/cm³|g/cm3)?(?![\\p{L}\\p{N}])");
    private static final Pattern NPSHA_PATTERN = Pattern.compile(
            "(?i)^(?:npsh\\s*available|available\\s*npsh|npsha|npsh)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(m|ft)?(?![\\p{L}\\p{N}])");
    private static final Pattern SOLIDS_PATTERN = Pattern.compile(
            "(?i)^(?:solids\\s*content|solids\\s*concentration|solids|particle\\s*size)\\s*[:=\\-]?\\s*"
                    + NUM_RANGE + "\\s*(%|ppm|mg/L|mm|µm)?(?![\\p{L}\\p{N}])");
    private static final Pattern PH_PATTERN = Pattern.compile(
            "(?i)^(?:pH\\s*value|pH\\s*range|pH)\\s*[:=\\-]?\\s*" + NUM_RANGE + "(?![\\p{L}\\p{N}])");

    private static final Pattern ADDITIONAL_KEY_VALUE = Pattern.compile(
            "^([A-Za-z][A-Za-z0-9\\s/\\-]{2,40})\\s*[:=]\\s*(.+)$");
    private static final Pattern STANDARD_OR_PROTECTION_LINE = Pattern.compile(
            "(?i)^(?:standard|design\\s*standard|protection(?:\\s*class)?|enclosure|power\\s*supply|electrical\\s*supply|flange\\s*rating|efficiency|impeller\\s*diameter|noise\\s*level)\\s*[:=\\-]\\s*(.+)$");
    private static final Pattern STANDALONE_STANDARD_TOKEN = Pattern.compile(
            "(?i)\\b(API\\s+610|ISO\\s+5199|ANSI\\s+B73\\.1|IP\\d{2}|\\d{2,4}V/\\d{2,3}Hz)\\b");

    private static final Pattern BIDDING_EXCLUSION = Pattern.compile(
            "(?i)\\b(bid\\s*bond|emd|turnover|net\\s*worth|submission\\s*deadline|bid\\s*validity|tender\\s*validity"
                    + "|pre[-\\s]?bid|bid\\s*opening|iso\\s*9001|iso\\s*14001|eligibility|liquidated\\s*damages"
                    + "|penalty|mandatory\\s*document|performance\\s*(?:bank\\s*)?guarantee|performance\\s*security|\\bpbg\\b"
                    + "|warranty|defect\\s*liability|retention\\s*money|delivery\\s*(?:period|schedule|time)"
                    + "|payment\\s*terms|advance\\s*payment|previous\\s*supply|supply\\s*experience|similar\\s*work"
                    + "|customer\\s*reference|gst\\s*registration|pan\\s*registration|oem\\s*authori[sz]ation"
                    + "|third[-\\s]?party\\s*inspection)\\b");

    public List<ExtractedParameter> extractFromClause(String clause, SourceLocation source) {
        if (clause == null || clause.isBlank()) {
            return List.of();
        }
        String trimmed = clause.trim();
        if (BIDDING_EXCLUSION.matcher(trimmed).find()) {
            return List.of();
        }

        List<ExtractedParameter> extracted = new ArrayList<>();

        matchNumericUnit(FLOW_LABELED, trimmed, PumpParameterType.FLOW_RATE, "Flow Rate", source)
                .or(() -> matchNumericUnit(FLOW_UNLABELED, trimmed, PumpParameterType.FLOW_RATE, "Flow Rate", source))
                .ifPresent(extracted::add);

        matchNumericUnit(HEAD_PATTERN, trimmed, PumpParameterType.HEAD, "Head", source)
                .ifPresent(extracted::add);

        matchNumericUnit(DISCHARGE_PRESSURE_PATTERN, trimmed, PumpParameterType.DISCHARGE_PRESSURE, "Discharge Pressure", source)
                .ifPresent(extracted::add);
        matchNumericUnit(SUCTION_PRESSURE_PATTERN, trimmed, PumpParameterType.SUCTION_PRESSURE, "Suction Pressure", source)
                .ifPresent(extracted::add);
        matchNumericUnit(DIFF_PRESSURE_PATTERN, trimmed, PumpParameterType.DIFFERENTIAL_PRESSURE, "Differential Pressure", source)
                .ifPresent(extracted::add);
        if (extracted.stream().noneMatch(p -> isPressureType(p.parameterType()))) {
            matchNumericUnit(GENERIC_PRESSURE_PATTERN, trimmed, PumpParameterType.PRESSURE, "Pressure", source)
                    .ifPresent(extracted::add);
        }

        matchNumericUnit(MOTOR_POWER_LABELED, trimmed, PumpParameterType.MOTOR_POWER, "Motor Power", source)
                .or(() -> matchNumericUnit(MOTOR_POWER_UNLABELED, trimmed, PumpParameterType.MOTOR_POWER, "Motor Power", source))
                .ifPresent(extracted::add);

        matchNumericUnit(VOLTAGE_PATTERN, trimmed, PumpParameterType.MOTOR_VOLTAGE, "Motor Voltage", source)
                .ifPresent(extracted::add);
        matchNumericUnit(FREQUENCY_PATTERN, trimmed, PumpParameterType.FREQUENCY, "Frequency", source)
                .ifPresent(extracted::add);
        matchNumericUnit(SPEED_PATTERN, trimmed, PumpParameterType.ROTATIONAL_SPEED, "Rotational Speed", source)
                .or(() -> matchNumericUnit(SPEED_UNLABELED, trimmed, PumpParameterType.ROTATIONAL_SPEED, "Rotational Speed", source))
                .ifPresent(extracted::add);

        Matcher phaseMatcher = PHASE_PATTERN.matcher(trimmed);
        if (phaseMatcher.find()) {
            String raw = phaseMatcher.group(1).trim();
            extracted.add(ExtractedParameter.extracted(
                    PumpParameterType.MOTOR_PHASE, "Motor Phase", raw, null, null, source));
        }

        extractMaterial(trimmed, source).ifPresent(extracted::add);
        extractOperatingCondition(trimmed, source).ifPresent(extracted::add);

        if (extracted.isEmpty()) {
            extractAdditionalSpec(trimmed, source).ifPresent(extracted::add);
        }

        return List.copyOf(extracted);
    }

    public boolean isKnownParameterLabel(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String lower = text.trim().toLowerCase(Locale.ROOT);
        return lower.matches("^(?:pump\\s*type|pump\\s*name|description|quantity|qty|number\\s*of\\s*pumps"
                + "|duty\\s*/\\s*standby|flow(?:\\s*rate)?|capacity|head|tdh|total\\s*dynamic\\s*head"
                + "|(?:discharge|suction|differential|design|operating|working)?\\s*pressure"
                + "|(?:motor\\s*)?power|voltage|frequency|speed|rotational\\s*speed|phase"
                + "|casing|impeller|shaft|mechanical\\s*seal|material(?:\\s*specifications?)?|wetted\\s*parts"
                + "|fluid(?:\\s*handled)?|medium|(?:operating\\s*)?temp(?:erature)?|viscosity|specific\\s*gravity|sg|npsha|npsh|solids(?:\\s*content)?|ph"
                + "|standard|design\\s*standard|protection(?:\\s*class)?|enclosure|flange\\s*rating|efficiency)$");
    }

    private Optional<ExtractedParameter> matchNumericUnit(
            Pattern pattern,
            String input,
            PumpParameterType type,
            String name,
            SourceLocation source) {
        Matcher matcher = pattern.matcher(input);
        if (!matcher.find()) {
            return Optional.empty();
        }
        String numeric = matcher.group(1).trim();
        String unit = matcher.groupCount() >= 2 && matcher.group(2) != null
                ? matcher.group(2).trim()
                : null;
        String raw = unit == null ? numeric : numeric + " " + unit;
        return Optional.of(ExtractedParameter.extracted(type, name, raw, numeric, unit, source));
    }

    private Optional<ExtractedParameter> extractMaterial(String input, SourceLocation source) {
        Matcher compMatcher = MATERIAL_COMPONENT_PATTERN.matcher(input);
        if (compMatcher.matches()) {
            String component = compMatcher.group(1).trim().toLowerCase(Locale.ROOT);
            String value = compMatcher.group(2).trim();
            if (value.isEmpty()) {
                return Optional.empty();
            }
            if (component.contains("casing") || component.contains("volute")) {
                return Optional.of(ExtractedParameter.extracted(
                        PumpParameterType.MATERIAL_CASING, "Casing Material", value, null, null, source));
            }
            if (component.contains("impeller")) {
                return Optional.of(ExtractedParameter.extracted(
                        PumpParameterType.MATERIAL_IMPELLER, "Impeller Material", value, null, null, source));
            }
            if (component.equals("shaft")) {
                return Optional.of(ExtractedParameter.extracted(
                        PumpParameterType.MATERIAL_SHAFT, "Shaft Material", value, null, null, source));
            }
            if (component.contains("seal")) {
                return Optional.of(ExtractedParameter.extracted(
                        PumpParameterType.MATERIAL_MECHANICAL_SEAL, "Mechanical Seal Material", value, null, null, source));
            }
        }

        Matcher unassignedMatcher = MATERIAL_UNASSIGNED_LABEL.matcher(input);
        if (unassignedMatcher.matches()) {
            String value = unassignedMatcher.group(1).trim();
            if (!value.isEmpty()) {
                return Optional.of(ExtractedParameter.extracted(
                        PumpParameterType.MATERIAL_UNASSIGNED, "Material Specification", value, null, null, source));
            }
        }

        Matcher tokenMatcher = STANDALONE_MATERIAL_TOKEN.matcher(input);
        if (tokenMatcher.find() && !input.contains(":")) {
            String token = tokenMatcher.group(1).trim();
            return Optional.of(ExtractedParameter.extracted(
                    PumpParameterType.MATERIAL_UNASSIGNED, "Material Specification", token, null, null, source));
        }

        return Optional.empty();
    }

    private Optional<ExtractedParameter> extractOperatingCondition(String input, SourceLocation source) {
        Matcher fluidMatcher = FLUID_PATTERN.matcher(input);
        if (fluidMatcher.matches()) {
            String value = fluidMatcher.group(1).trim();
            if (!value.isEmpty()) {
                return Optional.of(ExtractedParameter.extracted(
                        PumpParameterType.FLUID_HANDLED, "Fluid Handled", value, null, null, source));
            }
        }

        Optional<ExtractedParameter> temp = matchNumericUnit(
                TEMPERATURE_PATTERN, input, PumpParameterType.OPERATING_TEMPERATURE, "Operating Temperature", source)
                .or(() -> matchNumericUnit(
                        TEMPERATURE_UNLABELED, input, PumpParameterType.OPERATING_TEMPERATURE, "Operating Temperature", source));
        if (temp.isPresent()) {
            return temp;
        }

        Optional<ExtractedParameter> viscosity = matchNumericUnit(
                VISCOSITY_PATTERN, input, PumpParameterType.VISCOSITY, "Viscosity", source);
        if (viscosity.isPresent()) {
            return viscosity;
        }

        Optional<ExtractedParameter> sg = matchNumericUnit(
                SPECIFIC_GRAVITY_PATTERN, input, PumpParameterType.SPECIFIC_GRAVITY, "Specific Gravity", source);
        if (sg.isPresent()) {
            return sg;
        }

        Optional<ExtractedParameter> npsha = matchNumericUnit(
                NPSHA_PATTERN, input, PumpParameterType.NPSHA, "NPSHa", source);
        if (npsha.isPresent()) {
            return npsha;
        }

        Optional<ExtractedParameter> solids = matchNumericUnit(
                SOLIDS_PATTERN, input, PumpParameterType.SOLIDS_CONTENT, "Solids Content", source);
        if (solids.isPresent()) {
            return solids;
        }

        Matcher phMatcher = PH_PATTERN.matcher(input);
        if (phMatcher.find()) {
            String value = phMatcher.group(1).trim();
            return Optional.of(ExtractedParameter.extracted(
                    PumpParameterType.PH, "pH", value, value, null, source));
        }

        return Optional.empty();
    }

    private Optional<ExtractedParameter> extractAdditionalSpec(String input, SourceLocation source) {
        if (TECHNICAL_IDENTIFIER_ONLY.matcher(input).matches()) {
            return Optional.of(ExtractedParameter.extracted(
                    PumpParameterType.ADDITIONAL_TECHNICAL_SPEC, "Technical Identifier / Standard", input, null, null, source));
        }

        Matcher labeledStandard = STANDARD_OR_PROTECTION_LINE.matcher(input);
        if (labeledStandard.matches()) {
            String key = input.split("[:=\\-]", 2)[0].trim();
            String value = labeledStandard.group(1).trim();
            if (!value.isEmpty()) {
                return Optional.of(ExtractedParameter.extracted(
                        PumpParameterType.ADDITIONAL_TECHNICAL_SPEC, key, value, null, null, source));
            }
        }

        Matcher standaloneStd = STANDALONE_STANDARD_TOKEN.matcher(input);
        if (standaloneStd.find() && !input.contains(":")) {
            String token = standaloneStd.group(1).trim();
            return Optional.of(ExtractedParameter.extracted(
                    PumpParameterType.ADDITIONAL_TECHNICAL_SPEC, "Technical Standard / Rating", token, null, null, source));
        }

        Matcher genericKv = ADDITIONAL_KEY_VALUE.matcher(input);
        if (genericKv.matches()) {
            String key = genericKv.group(1).trim();
            String value = genericKv.group(2).trim();
            if (!value.isEmpty() && isLikelyTechnicalKey(key) && !isIdentificationKey(key)) {
                return Optional.of(ExtractedParameter.extracted(
                        PumpParameterType.ADDITIONAL_TECHNICAL_SPEC, key, value, null, null, source));
            }
        }
        return Optional.empty();
    }

    private boolean isPressureType(PumpParameterType type) {
        return type == PumpParameterType.DISCHARGE_PRESSURE
                || type == PumpParameterType.SUCTION_PRESSURE
                || type == PumpParameterType.DIFFERENTIAL_PRESSURE
                || type == PumpParameterType.PRESSURE;
    }

    private boolean isIdentificationKey(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        return lower.contains("pump name") || lower.contains("pump type")
                || lower.equals("description") || lower.equals("quantity")
                || lower.equals("qty") || lower.contains("duty");
    }

    private boolean isLikelyTechnicalKey(String key) {
        String lower = key.toLowerCase(Locale.ROOT);
        return lower.contains("efficiency") || lower.contains("flange")
                || lower.contains("insulation") || lower.contains("noise")
                || lower.contains("impeller") || lower.contains("bearing")
                || lower.contains("coupling") || lower.contains("nozzle")
                || lower.contains("lubrication") || lower.contains("cooling")
                || lower.contains("paint") || lower.contains("motor")
                || lower.contains("voltage") || lower.equals("supply")
                || lower.contains("power supply") || lower.contains("electrical supply")
                || lower.contains("water supply") || lower.contains("fluid supply");
    }
}
