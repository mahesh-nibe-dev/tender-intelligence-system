package com.tis.tenderintelligence.extractor;

import com.tis.tenderintelligence.model.BiddingCondition;
import com.tis.tenderintelligence.model.BiddingConditionType;
import com.tis.tenderintelligence.model.SourceLocation;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Deterministic, rule-based extractor that identifies and classifies bidding conditions
 * from normalized tender lines while excluding technical pump parameters.
 */
@Component
public class BiddingConditionExtractor {

    private static final String NUMBER = "[0-9]+(?:,[0-9]{3}|,[0-9]{2})*(?:\\.[0-9]+)?";
    private static final String NUMBER_OR_RANGE =
            "(" + NUMBER + "(?:\\s*(?:-|–|\\bto\\b)\\s*" + NUMBER + ")?)";
    private static final String SCALE_WORDS =
            "(?:crores?|cr\\.?|lakhs?|lacs?|millions?|billions?|thousands?)";

    private static final Pattern CURRENCY_PREFIX_PATTERN = Pattern.compile(
            "(?i)(?:\\b(INR|Rs\\.?|USD|EUR|GBP|AED|SAR)\\s*|([₹$€£])\\s*)"
                    + "(" + NUMBER + ")"
                    + "(?:\\s*(" + SCALE_WORDS + "))?(?![\\p{L}\\p{N}])");
    private static final Pattern CURRENCY_SUFFIX_PATTERN = Pattern.compile(
            "(?i)\\b(" + NUMBER + ")\\s*(" + SCALE_WORDS + ")?\\s*(INR|USD|EUR|GBP|AED|SAR)\\b");
    private static final Pattern PERCENTAGE_PATTERN = Pattern.compile(
            "(?i)" + NUMBER_OR_RANGE + "\\s*(%|percent(?:age)?)");
    private static final Pattern DURATION_PATTERN = Pattern.compile(
            "(?i)\\b(" + NUMBER + "(?:\\s*(?:-|–|\\bto\\b)\\s*" + NUMBER + ")?\\+?)\\s*"
                    + "(calendar\\s+days?|working\\s+days?|business\\s+days?|days?|weeks?|months?|years?|yrs?)\\b");
    private static final Pattern DATE_TIME_PATTERN = Pattern.compile(
            "(?i)(\\d{4}-\\d{2}-\\d{2}(?:[T\\s]+\\d{1,2}:\\d{2}(?::\\d{2})?(?:\\s*(?:AM|PM|UTC|GMT|IST|EST|CST|hrs))?)?"
                    + "|\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}(?:\\s*(?:at|,)?\\s*\\d{1,2}:\\d{2}(?:\\s*(?:AM|PM|UTC|GMT|IST|hrs))?)?"
                    + "|\\d{1,2}\\.\\d{1,2}\\.\\d{4}(?:\\s*(?:at|,)?\\s*\\d{1,2}:\\d{2}(?:\\s*(?:AM|PM|UTC|GMT|IST|hrs))?)?"
                    + "|\\d{1,2}\\s+(?:Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t(?:ember)?)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\\s+\\d{4}(?:\\s*(?:at|,)?\\s*\\d{1,2}:\\d{2}(?:\\s*(?:AM|PM|UTC|GMT|IST|hrs))?)?"
                    + "|(?:Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t(?:ember)?)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\\s+\\d{1,2},?\\s+\\d{4}(?:\\s*(?:at|,)?\\s*\\d{1,2}:\\d{2}(?:\\s*(?:AM|PM|UTC|GMT|IST|hrs))?)?)");

    private static final Pattern KNOWN_CONDITION_LABEL = Pattern.compile(
            "(?i)^(?:e\\.?m\\.?d\\.?|emd\\s+amount|earnest\\s+money(?:\\s+deposit)?|bid\\s+security(?:\\s+amount|\\s+validity|\\s+exemption)?"
                    + "|bank\\s+guarantee|average\\s+annual\\s+turnover|minimum\\s+annual\\s+turnover|annual\\s+turnover|turnover"
                    + "|minimum\\s+net\\s+worth|net\\s+worth|profitability|audited\\s+financial\\s+statements?"
                    + "|years?\\s+of\\s+experience|minimum\\s+experience|experience|similar\\s+work(?:\\s+experience)?|completed\\s+projects?|customer\\s+references?"
                    + "|iso\\s+certifications?|quality\\s+certifications?|oem\\s+authori[sz]ation|manufacturer(?:'s)?\\s+authori[sz]ation"
                    + "|gst\\s*(?:registration|number)?|pan\\s*(?:registration|number)?|statutory\\s+registrations?"
                    + "|bid\\s+submission\\s+deadline|submission\\s+deadline|technical\\s+bid\\s+submission|financial\\s+bid\\s+submission"
                    + "|tender\\s+validity|bid\\s+validity|validity|pre[\\s-]?bid\\s+meeting|bid\\s+opening\\s+date|mandatory\\s+documents?"
                    + "|payment\\s+terms|terms\\s+of\\s+payment|advance\\s+payment|retention\\s+money|liquidated\\s+damages"
                    + "|performance\\s+security|performance\\s+bank\\s+guarantee|pbg|delivery\\s+period|warranty(?:\\s+period)?|defect\\s+liability\\s+period"
                    + "|inspection(?:\\s+requirements?)?|testing\\s+requirements?|installation\\s*(?:&|and)\\s*commissioning"
                    + "|after[\\s-]?sales\\s+support|maintenance\\s+requirements?|penalty|termination|incoterms|price\\s+basis)\\s*[:\\-]?$");

    private static final Pattern SECTION_HEADER_PATTERN = Pattern.compile(
            "(?i)^(?:(?:section|clause|part|article|schedule|annexure)\\s+[A-Z0-9IVX]+(?:\\.[0-9]+)*\\s*[:\\-–.]?\\s+.*|"
                    + "\\d+(?:\\.\\d+){0,2}\\s+[A-Za-z][A-Za-z\\s/&\\-]{2,60}:?|"
                    + "(?:BID\\s+SECURITY|FINANCIAL\\s+ELIGIBILITY|EXPERIENCE\\s*(?:&|AND)\\s*QUALIFICATION|"
                    + "STATUTORY\\s+ELIGIBILITY|SUBMISSION\\s+SCHEDULE|COMMERCIAL\\s+TERMS|CONTRACTUAL\\s+CONDITIONS|"
                    + "ELIGIBILITY\\s+CRITERIA|TERMS\\s+AND\\s+CONDITIONS))$");

    private static final Pattern PUMP_TAG_PREFIX = Pattern.compile(
            "^(?:P|PU)-[0-9]{1,4}[A-Z]?(?:/[A-Z])?(?:\\s*[:\\-–—].*|$)|(?i)^Pump\\s*(?:-|#|No\\.?\\s*)\\s*[0-9]{1,4}.*$");
    private static final Pattern PURE_PUMP_TECH_LABEL = Pattern.compile(
            "(?i)^(?:flow\\s*rate|rated\\s*flow|discharge\\s*flow|capacity|total\\s*dynamic\\s*head|differential\\s*head|"
                    + "rated\\s*head|total\\s*head|tdh|head|discharge\\s*pressure|suction\\s*pressure|design\\s*pressure|"
                    + "operating\\s*pressure|motor\\s*power|rated\\s*power|shaft\\s*power|motor\\s*voltage|supply\\s*voltage|"
                    + "voltage|frequency|rotational\\s*speed|motor\\s*speed|rpm|casing|impeller|shaft|mechanical\\s*seal|"
                    + "material\\s*specifications?|fluid(?:\\s*handled)?|operating\\s*temp(?:erature)?|temperature|"
                    + "viscosity|specific\\s*gravity|npsha?|solids\\s*content|ph|pump\\s*type|duty\\s*/\\s*standby)\\s*[:=\\-].*$");

    private static final Pattern BIDDING_CUE_WORDS = Pattern.compile(
            "(?i)\\b(?:e\\.?m\\.?d\\.?|earnest\\s+money|bid\\s+security|bank\\s+guarantee|turnover|net\\s+worth|"
                    + "profitability|audited\\s+(?:financial|balance|accounts)|experience|similar\\s+work|completed\\s+projects?|"
                    + "customer\\s+references?|performance\\s+certificates?|iso\\s*9001|iso\\s*14001|iso\\s*45001|ohsas|"
                    + "oem\\s+authori[sz]|manufacturer(?:'s)?\\s+authori[sz]|gstin?|pan\\s+(?:card|number|registration)|"
                    + "statutory\\s+registration|bid\\s+submission|technical\\s+bid|financial\\s+bid|tender\\s+validity|"
                    + "bid\\s+validity|pre[\\s-]?bid|bid\\s+opening|mandatory\\s+documents?|payment\\s+terms|"
                    + "advance\\s+payment|retention\\s+money|liquidated\\s+damages|performance\\s+security|"
                    + "performance\\s+bank\\s+guarantee|pbg|delivery\\s+period|warranty|defect\\s+liability|dlp|"
                    + "third[\\s-]?party\\s+inspection|factory\\s+acceptance\\s+test|witness(?:ed)?\\s+test|"
                    + "after[\\s-]?sales|maintenance\\s+contract|amc|penalty|termination|incoterms|arbitration|"
                    + "force\\s+majeure|bidder|tenderer|exemption)\\b");

    private static final Pattern MISSING_VALUE_TEXT = Pattern.compile(
            "(?i)^(?:not\\s+specified|not\\s+applicable|n/?a|nil|none|absent|not\\s+mentioned|not\\s+provided|-+|—+)$");
    private static final Pattern AMBIGUOUS_TEXT = Pattern.compile(
            "(?i)\\b(?:tbd|to\\s+be\\s+(?:decided|determined|confirmed|finalized|specified|announced|advised|communicated|intimated)|"
                    + "pending\\s+confirmation|as\\s+per\\s+(?:negotiation|discussion|annexure)|at\\s+purchaser(?:'s)?\\s+discretion|"
                    + "at\\s+buyer(?:'s)?\\s+discretion|subject\\s+to\\s+(?:approval|finalization|clarification)|unclear)\\b");

    // Category A: Bid Security
    private static final Pattern EMD_PATTERN = Pattern.compile(
            "(?i)\\b(?:earnest\\s+money\\s+deposit|earnest\\s+money|e\\.?m\\.?d\\.?|bid\\s+security(?:\\s+amount|\\s+deposit)?)\\b");
    private static final Pattern EMD_EXEMPTION_PATTERN = Pattern.compile(
            "(?i)\\b(?:(?:emd|bid\\s+security)\\b[^.;]{0,60}\\bexempt(?:ed|ion)?|exempt(?:ed|ion)?\\b[^.;]{0,60}\\b(?:emd|bid\\s+security))\\b");
    private static final Pattern BID_SECURITY_VALIDITY_PATTERN = Pattern.compile(
            "(?i)\\b(?:(?:emd|earnest\\s+money|bid\\s+security|bank\\s+guarantee)\\b[^.;]{0,80}\\bvalid(?:ity)?\\b|"
                    + "valid(?:ity)?\\s+(?:of|for)\\s+(?:emd|bid\\s+security))");
    private static final Pattern BANK_GUARANTEE_PATTERN = Pattern.compile(
            "(?i)\\b(?:bank\\s+guarantee|b\\.?g\\.?)\\b");

    // Category B: Financial Eligibility
    private static final Pattern TURNOVER_PATTERN = Pattern.compile(
            "(?i)\\b(?:average\\s+annual\\s+turnover|minimum\\s+annual\\s+turnover|annual\\s+turnover|turnover)\\b");
    private static final Pattern MULTI_YEAR_WINDOW_PATTERN = Pattern.compile(
            "(?i)\\b(?:previous|last|past|preceding)\\s+(?:[2-9]|two|three|four|five)\\s+(?:financial\\s+)?years?\\b");
    private static final Pattern TURNOVER_BASIS_CLEAR = Pattern.compile(
            "(?i)\\b(?:average|each\\s+year|every\\s+year|per\\s+annum|each\\s+of\\s+the|cumulative|aggregate|any\\s+(?:one|1)\\s+year|minimum\\s+annual)\\b");
    private static final Pattern NET_WORTH_PATTERN = Pattern.compile(
            "(?i)\\b(?:minimum\\s+net\\s+worth|net\\s+worth|networth)\\b");
    private static final Pattern PROFITABILITY_PATTERN = Pattern.compile(
            "(?i)\\b(?:profitability|profit[\\s-]+making|positive\\s+net\\s+profit|net\\s+profit)\\b");
    private static final Pattern AUDITED_STATEMENTS_PATTERN = Pattern.compile(
            "(?i)\\b(?:audited\\s+(?:financial\\s+statements?|balance\\s+sheets?|annual\\s+accounts?|accounts)|profit\\s*(?:&|and)\\s*loss\\s+statements?)\\b");

    // Category C: Experience & Qualification
    private static final Pattern YEARS_EXPERIENCE_PATTERN = Pattern.compile(
            "(?i)(?:minimum\\s+)?(" + NUMBER + "\\+?)\\s*(years?|yrs?)\\s+(?:of\\s+)?(?:relevant\\s+|proven\\s+)?experience|"
                    + "\\bexperience\\s*(?:of\\s+at\\s+least|minimum|:)?\\s*(" + NUMBER + "\\+?)\\s*(years?|yrs?)\\b");
    private static final Pattern SIMILAR_WORK_PATTERN = Pattern.compile(
            "(?i)\\b(?:similar\\s+(?:work|projects?|supplies?|orders?|pumps?)|previous\\s+(?:supply|installation|commissioning|experience)|prior\\s+experience|track\\s+record)\\b");
    private static final Pattern COMPLETED_PROJECTS_PATTERN = Pattern.compile(
            "(?i)\\b(?:completed\\s+(?:[0-9]+\\s+)?(?:similar\\s+)?(?:projects?|contracts?|works?|orders?)|successfully\\s+executed|work\\s+orders?\\s+of\\s+value)\\b");
    private static final Pattern PROJECT_COUNT_PATTERN = Pattern.compile(
            "(?i)\\b([0-9]+)\\s+(?:similar\\s+|completed\\s+)?(?:projects?|contracts?|works?|orders?|installations?)\\b");
    private static final Pattern CUSTOMER_REFERENCES_PATTERN = Pattern.compile(
            "(?i)\\b(?:customer\\s+references?|client\\s+references?|end[\\s-]?user\\s+certificates?|performance\\s+certificates?)\\b");

    // Category D: Technical & Statutory Eligibility
    private static final Pattern ISO_CERT_PATTERN = Pattern.compile(
            "(?i)\\b(ISO\\s*(?:9001|14001|45001|27001|50001)(?::\\d{4})?|OHSAS\\s*18001)\\b");
    private static final Pattern ISO_CONTEXTUAL_CERT = Pattern.compile(
            "(?i)\\b(ISO\\s*\\d{4,5}(?::\\d{4})?)\\b[^.;]{0,40}\\b(?:certif(?:ication|ied)|management\\s+system)\\b");
    private static final Pattern QUALITY_CERT_PATTERN = Pattern.compile(
            "(?i)\\b(?:quality\\s+certifications?|ce\\s+mark(?:ing)?|atex\\s+certif(?:icate|ied)|bis\\s+certif(?:ication|ied)|type\\s+test\\s+certificate)\\b");
    private static final Pattern OEM_AUTH_PATTERN = Pattern.compile(
            "(?i)\\b(?:manufacturer(?:'s)?\\s+authori[sz]ation(?:\\s+form|\\s+letter|\\s+certificate)?|oem\\s+authori[sz]ation(?:\\s+form|\\s+letter|\\s+certificate)?|maf\\b|authori[sz]ed\\s+(?:dealer|distributor|representative|partner)|oem\\s+only|original\\s+equipment\\s+manufacturer)\\b");
    private static final Pattern GST_PATTERN = Pattern.compile(
            "(?i)\\b(?:gst\\s*(?:registration|certificate|number|in)?|gstin)\\b");
    private static final Pattern PAN_PATTERN = Pattern.compile(
            "(?i)\\b(?:pan\\s+(?:card|number|registration|copy)|permanent\\s+account\\s+number|gst\\s*(?:&|and|/|,)\\s*pan|pan\\s*(?:&|and|/|,)\\s*gst)\\b");
    private static final Pattern STATUTORY_REG_PATTERN = Pattern.compile(
            "(?i)\\b(?:statutory\\s+registrations?|tax\\s+clearance|trade\\s+licen[sc]e|incorporation\\s+certificate|msme\\s+registration|udyam\\s+registration)\\b");

    // Category E: Submission & Deadlines
    private static final Pattern TECH_BID_DEADLINE_PATTERN = Pattern.compile(
            "(?i)\\btechnical\\s+bid\\s+submission(?:\\s+deadline|\\s+date|\\s+due\\s+date)?\\b");
    private static final Pattern FIN_BID_DEADLINE_PATTERN = Pattern.compile(
            "(?i)\\b(?:financial|price|commercial)\\s+bid\\s+submission(?:\\s+deadline|\\s+date|\\s+due\\s+date)?\\b");
    private static final Pattern BID_DEADLINE_PATTERN = Pattern.compile(
            "(?i)\\b(?:bid\\s+submission\\s+(?:deadline|due\\s+date|date)|submission\\s+deadline|last\\s+date\\s+(?:for|of)\\s+(?:bid\\s+)?submission|closing\\s+date)\\b");
    private static final Pattern TENDER_VALIDITY_PATTERN = Pattern.compile(
            "(?i)\\b(?:tender\\s+validity|bid\\s+validity|offer\\s+validity|validity\\s+of\\s+(?:bid|tender|offer))\\b");
    private static final Pattern GENERIC_VALIDITY_PATTERN = Pattern.compile("(?i)^validity\\s*[:\\-]");
    private static final Pattern PRE_BID_PATTERN = Pattern.compile(
            "(?i)\\b(?:pre[\\s-]?bid\\s+meeting|pre[\\s-]?bid\\s+conference|clarification\\s+meeting)\\b");
    private static final Pattern BID_OPENING_PATTERN = Pattern.compile(
            "(?i)\\b(?:bid\\s+opening(?:\\s+date)?|opening\\s+of\\s+(?:technical\\s+|financial\\s+)?bids?)\\b");
    private static final Pattern DOC_SUBMISSION_PATTERN = Pattern.compile(
            "(?i)\\b(?:mandatory\\s+documents?|documents?\\s+to\\s+be\\s+submitted|bid\\s+enclosures?|sealed\\s+cover[\\s-]?[12])\\b");

    // Category F: Commercial Conditions
    private static final Pattern PBG_PATTERN = Pattern.compile(
            "(?i)\\b(?:performance\\s+bank\\s+guarantee|performance\\s+security|performance\\s+bond|pbg\\b|security\\s+deposit)\\b");
    private static final Pattern PAYMENT_TERMS_PATTERN = Pattern.compile(
            "(?i)\\b(?:payment\\s+terms|terms\\s+of\\s+payment|payment\\s+schedule|payment\\s+shall\\s+be\\s+made)\\b");
    private static final Pattern ADVANCE_PAYMENT_PATTERN = Pattern.compile(
            "(?i)\\b(?:advance\\s+payment|mobilization\\s+advance)\\b");
    private static final Pattern RETENTION_PATTERN = Pattern.compile(
            "(?i)\\b(?:retention\\s+(?:money|amount|deposit))\\b");
    private static final Pattern LD_PATTERN = Pattern.compile(
            "(?i)\\b(?:liquidated\\s+damages|l\\.?d\\.?(?:\\s*(?:clause|rate|@|:|\\bof\\b|\\bat\\b)))\\b");
    private static final Pattern DELIVERY_PATTERN = Pattern.compile(
            "(?i)\\b(?:delivery\\s+(?:period|schedule|time|timeline|within)|completion\\s+period|supply\\s+within|lead\\s+time)\\b");
    private static final Pattern WARRANTY_PATTERN = Pattern.compile(
            "(?i)\\b(?:warranty(?:\\s+period)?|guarantee\\s+period)\\b");
    private static final Pattern DLP_PATTERN = Pattern.compile(
            "(?i)\\b(?:defect\\s+liability\\s+period|d\\.?l\\.?p\\.?)\\b");

    // Category G: Contractual Conditions
    private static final Pattern INSPECTION_TESTING_PATTERN = Pattern.compile(
            "(?i)\\b(?:third[\\s-]?party\\s+inspection|pre[\\s-]?dispatch\\s+inspection|factory\\s+acceptance\\s+test|fat\\b|"
                    + "witness(?:ed)?\\s+(?:performance\\s+)?test|hydrostatic\\s+test|inspection\\s+(?:requirements?|and\\s+testing))\\b");
    private static final Pattern INSTALL_COMM_PATTERN = Pattern.compile(
            "(?i)\\b(?:installation\\s*(?:&|and)\\s*commissioning|erection\\s*(?:&|and)\\s*commissioning|site\\s+commissioning)\\b");
    private static final Pattern AFTER_SALES_PATTERN = Pattern.compile(
            "(?i)\\b(?:after[\\s-]?sales\\s+(?:support|service)|annual\\s+maintenance|amc\\b|maintenance\\s+(?:contract|obligation|support)|spares?\\s+availability)\\b");
    private static final Pattern PENALTY_PATTERN = Pattern.compile("(?i)\\b(?:penalty|penalties|forfeiture)\\b");
    private static final Pattern TERMINATION_PATTERN = Pattern.compile(
            "(?i)\\b(?:termination(?:\\s+of\\s+contract)?|right\\s+to\\s+terminate|cancel(?:lation)?\\s+of\\s+contract)\\b");
    private static final Pattern OTHER_CONTRACTUAL_PATTERN = Pattern.compile(
            "(?i)\\b(?:indemnit(?:y|ies)|governing\\s+law|jurisdiction|arbitration|force\\s+majeure|confidentiality|transit\\s+insurance)\\b");

    // Category H: Other Bidding Conditions & Unresolved
    private static final Pattern OTHER_BIDDING_PATTERN = Pattern.compile(
            "(?i)\\b(?:incoterms?|cif|fob|ddp|ex[\\s-]?works|firm\\s+price|price\\s+variation|joint\\s+venture|consortium|site\\s+visit)\\b");
    private static final Pattern OBLIGATORY_BIDDER_CLAUSE = Pattern.compile(
            "(?i)\\b(?:bidder|tenderer|vendor|contractor|supplier)\\b.*\\b(?:shall|must|required|should|need\\s+to|responsible)\\b");

    private static final Pattern RIGHT_HAND_VALUE = Pattern.compile("^[^:]{2,60}:\\s*(.+)$");
    private static final Pattern RATE_CAP_CONTEXT = Pattern.compile(
            "(?i)\\b(per\\s+(?:week|day|month)(?:\\s+of\\s+delay)?(?:\\s*(?:,\\s*)?(?:up\\s+to|subject\\s+to|capped\\s+at|max(?:imum)?(?:\\s+of)?)\\s+[0-9]+(?:\\.[0-9]+)?\\s*%)?|(?:up\\s+to|max(?:imum)?(?:\\s+of)?|capped\\s+at)\\s+[0-9]+(?:\\.[0-9]+)?\\s*%)");

    private static final Set<String> SENTENCE_ABBREVIATIONS = Set.of(
            "rs", "no", "sr", "mr", "dr", "ms", "st", "cl", "pt", "approx", "min", "max",
            "etc", "ref", "sec", "pvt", "ltd", "e.g", "i.e", "vs", "fig");

    public boolean isKnownConditionLabel(String cellText) {
        if (cellText == null || cellText.isBlank()) {
            return false;
        }
        return KNOWN_CONDITION_LABEL.matcher(cellText.trim()).matches();
    }

    public boolean isSectionHeader(String lineText) {
        if (lineText == null || lineText.isBlank()) {
            return false;
        }
        String trimmed = lineText.trim();
        if (trimmed.length() > 90 || CURRENCY_PREFIX_PATTERN.matcher(trimmed).find()
                || PERCENTAGE_PATTERN.matcher(trimmed).find()
                || DATE_TIME_PATTERN.matcher(trimmed).find()) {
            return false;
        }
        return SECTION_HEADER_PATTERN.matcher(trimmed).matches();
    }

    public List<String> splitClauses(String lineText) {
        if (lineText == null || lineText.isBlank()) {
            return List.of();
        }
        List<String> clauses = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (int i = 0; i < lineText.length(); i++) {
            char ch = lineText.charAt(i);
            if (ch == ';') {
                addIfNotBlank(clauses, current);
                current.setLength(0);
                continue;
            }
            if (ch == '.' && isSentenceBoundary(lineText, i)) {
                current.append(ch);
                addIfNotBlank(clauses, current);
                current.setLength(0);
                continue;
            }
            current.append(ch);
        }
        addIfNotBlank(clauses, current);
        return clauses;
    }

    public List<BiddingCondition> extractFromClause(String clause, SourceLocation source, String sectionContext) {
        if (clause == null || clause.isBlank()) {
            return List.of();
        }
        String trimmed = clause.trim();
        if (isPurePumpTechnicalSpec(trimmed)) {
            return List.of();
        }

        List<BiddingCondition> extracted = new ArrayList<>();

        extractBidSecurityConditions(trimmed, source, sectionContext, extracted);
        extractFinancialConditions(trimmed, source, sectionContext, extracted);
        extractExperienceConditions(trimmed, source, sectionContext, extracted);
        extractStatutoryAndCertificationConditions(trimmed, source, sectionContext, extracted);
        extractSubmissionAndDeadlineConditions(trimmed, source, sectionContext, extracted);
        extractCommercialConditions(trimmed, source, sectionContext, extracted);
        extractContractualConditions(trimmed, source, sectionContext, extracted);

        if (extracted.isEmpty()) {
            extractOtherOrUnresolved(trimmed, source, sectionContext).ifPresent(extracted::add);
        }
        return extracted;
    }

    private void extractBidSecurityConditions(
            String clause, SourceLocation source, String sectionContext, List<BiddingCondition> out) {
        if (EMD_EXEMPTION_PATTERN.matcher(clause).find()) {
            String value = extractRightHandOrNull(clause);
            out.add(buildTextCondition(
                    BiddingConditionType.BID_SECURITY_EXEMPTION, clause, value, source, sectionContext));
            return;
        }

        boolean isPbgClause = PBG_PATTERN.matcher(clause).find();
        boolean hasEmd = EMD_PATTERN.matcher(clause).find();
        boolean hasValidity = !isPbgClause
                && (BID_SECURITY_VALIDITY_PATTERN.matcher(clause).find()
                        || (GENERIC_VALIDITY_PATTERN.matcher(clause).find() && isBidSecuritySection(sectionContext)));
        boolean hasBg = BANK_GUARANTEE_PATTERN.matcher(clause).find() && !isPbgClause;
        boolean emittedEmd = false;

        if (hasEmd) {
            Optional<ValueUnit> amountOrPct = extractAmountOrPercentage(clause);
            String bgNote = hasBg ? "Bank Guarantee" : null;
            String combinedContext = mergeContext(sectionContext, bgNote);

            if (amountOrPct.isPresent()) {
                ValueUnit vu = amountOrPct.get();
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.EMD, clause, vu.value(), vu.unit(), source, combinedContext));
                emittedEmd = true;
            } else if (!hasValidity && !hasBg) {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.EMD, clause, source, combinedContext,
                        "EMD mentioned without an explicit amount or percentage"));
                emittedEmd = true;
            }
        }

        if (hasValidity) {
            Optional<ValueUnit> duration = extractDuration(clause);
            if (duration.isPresent()) {
                ValueUnit vu = duration.get();
                String ctx = mergeContext(sectionContext, hasEmd ? "Bid security validity" : null);
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.BID_SECURITY_VALIDITY, clause, vu.value(), vu.unit(), source, ctx));
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.BID_SECURITY_VALIDITY, clause, source, sectionContext,
                        "Bid security validity mentioned without explicit duration"));
            }
        }

        if (hasBg && !emittedEmd && !hasValidity) {
            String value = extractRightHandOrNull(clause);
            out.add(buildTextCondition(BiddingConditionType.BANK_GUARANTEE, clause, value, source, sectionContext));
        }
    }

    private void extractFinancialConditions(
            String clause, SourceLocation source, String sectionContext, List<BiddingCondition> out) {
        if (TURNOVER_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> amount = extractCurrencyAmount(clause);
            String periodContext = extractPeriodPhrase(clause);
            String ctx = mergeContext(sectionContext, periodContext);

            if (amount.isPresent()) {
                ValueUnit vu = amount.get();
                if (isAmbiguousPlaceholder(clause)) {
                    out.add(BiddingCondition.ambiguous(
                            BiddingConditionType.ANNUAL_TURNOVER, clause, vu.value(), vu.unit(),
                            source, ctx, "Turnover clause contains ambiguous/pending qualifier"));
                } else if (MULTI_YEAR_WINDOW_PATTERN.matcher(clause).find()
                        && !TURNOVER_BASIS_CLEAR.matcher(clause).find()) {
                    out.add(BiddingCondition.ambiguous(
                            BiddingConditionType.ANNUAL_TURNOVER, clause, vu.value(), vu.unit(),
                            source, ctx,
                            "Ambiguous multi-year turnover requirement: aggregation basis (average, per-year, or cumulative) not specified"));
                } else {
                    out.add(BiddingCondition.extracted(
                            BiddingConditionType.ANNUAL_TURNOVER, clause, vu.value(), vu.unit(), source, ctx));
                }
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.ANNUAL_TURNOVER, clause, source, ctx,
                        "Annual turnover mentioned without explicit monetary amount"));
            }
        }

        if (NET_WORTH_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> amount = extractCurrencyAmount(clause);
            if (amount.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.NET_WORTH, clause, amount.get().value(), amount.get().unit(),
                        source, sectionContext));
            } else if (clause.toLowerCase(Locale.ROOT).contains("positive")) {
                out.add(BiddingCondition.extracted(
                        BiddingConditionType.NET_WORTH, clause, "Positive", null, source, sectionContext));
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.NET_WORTH, clause, source, sectionContext,
                        "Net worth mentioned without explicit threshold"));
            }
        }

        if (PROFITABILITY_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> duration = extractDuration(clause);
            Optional<ValueUnit> amount = extractCurrencyAmount(clause);
            if (amount.isPresent()) {
                out.add(buildTextConditionWithValue(
                        BiddingConditionType.PROFITABILITY, clause, amount.get().value(), amount.get().unit(),
                        source, sectionContext));
            } else if (duration.isPresent()) {
                out.add(buildTextConditionWithValue(
                        BiddingConditionType.PROFITABILITY, clause, duration.get().value(), duration.get().unit(),
                        source, sectionContext));
            } else {
                out.add(buildTextCondition(
                        BiddingConditionType.PROFITABILITY, clause, extractRightHandOrNull(clause),
                        source, sectionContext));
            }
        }

        if (AUDITED_STATEMENTS_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> duration = extractDuration(clause);
            if (duration.isPresent()) {
                out.add(buildTextConditionWithValue(
                        BiddingConditionType.AUDITED_FINANCIAL_STATEMENTS, clause,
                        duration.get().value(), duration.get().unit(), source, sectionContext));
            } else {
                out.add(buildTextCondition(
                        BiddingConditionType.AUDITED_FINANCIAL_STATEMENTS, clause,
                        extractRightHandOrNull(clause), source, sectionContext));
            }
        }
    }

    private void extractExperienceConditions(
            String clause, SourceLocation source, String sectionContext, List<BiddingCondition> out) {
        Matcher yearsMatcher = YEARS_EXPERIENCE_PATTERN.matcher(clause);
        boolean matchedYears = false;
        if (yearsMatcher.find()) {
            String years = yearsMatcher.group(1) != null ? yearsMatcher.group(1) : yearsMatcher.group(3);
            String unit = yearsMatcher.group(2) != null ? yearsMatcher.group(2) : yearsMatcher.group(4);
            out.add(buildPossiblyAmbiguous(
                    BiddingConditionType.YEARS_OF_EXPERIENCE, clause, years, unit, source, sectionContext));
            matchedYears = true;
        }

        if (COMPLETED_PROJECTS_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> amount = extractCurrencyAmount(clause);
            Matcher countMatcher = PROJECT_COUNT_PATTERN.matcher(clause);
            if (amount.isPresent()) {
                String countCtx = countMatcher.find() ? countMatcher.group(0) : null;
                out.add(buildTextConditionWithValue(
                        BiddingConditionType.COMPLETED_PROJECTS, clause, amount.get().value(), amount.get().unit(),
                        source, mergeContext(sectionContext, countCtx)));
            } else if (countMatcher.find()) {
                out.add(buildTextConditionWithValue(
                        BiddingConditionType.COMPLETED_PROJECTS, clause, countMatcher.group(1), "projects",
                        source, sectionContext));
            } else {
                out.add(buildTextCondition(
                        BiddingConditionType.COMPLETED_PROJECTS, clause, extractRightHandOrNull(clause),
                        source, sectionContext));
            }
        } else if (SIMILAR_WORK_PATTERN.matcher(clause).find() && !matchedYears) {
            Optional<ValueUnit> amount = extractCurrencyAmount(clause);
            Optional<ValueUnit> duration = extractDuration(clause);
            if (amount.isPresent()) {
                out.add(buildTextConditionWithValue(
                        BiddingConditionType.SIMILAR_WORK_EXPERIENCE, clause,
                        amount.get().value(), amount.get().unit(), source, sectionContext));
            } else if (duration.isPresent()) {
                out.add(buildTextConditionWithValue(
                        BiddingConditionType.SIMILAR_WORK_EXPERIENCE, clause,
                        duration.get().value(), duration.get().unit(), source, sectionContext));
            } else {
                out.add(buildTextCondition(
                        BiddingConditionType.SIMILAR_WORK_EXPERIENCE, clause, extractRightHandOrNull(clause),
                        source, sectionContext));
            }
        }

        if (CUSTOMER_REFERENCES_PATTERN.matcher(clause).find()) {
            Matcher countMatcher = Pattern.compile("(?i)\\b([0-9]+)\\s+(?:customer|client|end[\\s-]?user|performance)").matcher(clause);
            String count = countMatcher.find() ? countMatcher.group(1) : extractRightHandOrNull(clause);
            out.add(buildTextConditionWithValue(
                    BiddingConditionType.CUSTOMER_REFERENCES, clause, count,
                    count != null && count.matches("[0-9]+") ? "references" : null, source, sectionContext));
        }
    }

    private void extractStatutoryAndCertificationConditions(
            String clause, SourceLocation source, String sectionContext, List<BiddingCondition> out) {
        Set<String> seenIsoTokens = new LinkedHashSet<>();
        Matcher isoMatcher = ISO_CERT_PATTERN.matcher(clause);
        while (isoMatcher.find()) {
            String isoCode = isoMatcher.group(1).replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
            if (seenIsoTokens.add(isoCode)) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.ISO_CERTIFICATION, clause, isoCode, null, source, sectionContext));
            }
        }
        if (seenIsoTokens.isEmpty()) {
            Matcher ctxIsoMatcher = ISO_CONTEXTUAL_CERT.matcher(clause);
            while (ctxIsoMatcher.find()) {
                String isoCode = ctxIsoMatcher.group(1).replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
                if (!isoCode.startsWith("ISO 5199") && seenIsoTokens.add(isoCode)) {
                    out.add(buildPossiblyAmbiguous(
                            BiddingConditionType.ISO_CERTIFICATION, clause, isoCode, null, source, sectionContext));
                }
            }
        }

        if (QUALITY_CERT_PATTERN.matcher(clause).find() && seenIsoTokens.isEmpty()) {
            out.add(buildTextCondition(
                    BiddingConditionType.QUALITY_PRODUCT_CERTIFICATION, clause,
                    extractRightHandOrNull(clause), source, sectionContext));
        }

        if (OEM_AUTH_PATTERN.matcher(clause).find()) {
            String value = Optional.ofNullable(extractRightHandOrNull(clause)).orElse("Required");
            out.add(buildTextCondition(
                    BiddingConditionType.OEM_AUTHORIZATION, clause, value, source, sectionContext));
        }

        if (GST_PATTERN.matcher(clause).find()) {
            String value = Optional.ofNullable(extractRightHandOrNull(clause)).orElse("Required");
            out.add(buildTextCondition(
                    BiddingConditionType.GST_REGISTRATION, clause, value, source, sectionContext));
        }

        if (PAN_PATTERN.matcher(clause).find()) {
            String value = Optional.ofNullable(extractRightHandOrNull(clause)).orElse("Required");
            out.add(buildTextCondition(
                    BiddingConditionType.PAN_REGISTRATION, clause, value, source, sectionContext));
        }

        if (STATUTORY_REG_PATTERN.matcher(clause).find()) {
            out.add(buildTextCondition(
                    BiddingConditionType.STATUTORY_REGISTRATION, clause,
                    extractRightHandOrNull(clause), source, sectionContext));
        }
    }

    private void extractSubmissionAndDeadlineConditions(
            String clause, SourceLocation source, String sectionContext, List<BiddingCondition> out) {
        if (TECH_BID_DEADLINE_PATTERN.matcher(clause).find()) {
            emitDateOrTextCondition(
                    BiddingConditionType.TECHNICAL_BID_SUBMISSION, clause, source, sectionContext, out);
        } else if (FIN_BID_DEADLINE_PATTERN.matcher(clause).find()) {
            emitDateOrTextCondition(
                    BiddingConditionType.FINANCIAL_BID_SUBMISSION, clause, source, sectionContext, out);
        } else if (BID_DEADLINE_PATTERN.matcher(clause).find()) {
            emitDateOrTextCondition(
                    BiddingConditionType.BID_SUBMISSION_DEADLINE, clause, source, sectionContext, out);
        }

        if (TENDER_VALIDITY_PATTERN.matcher(clause).find()
                || (GENERIC_VALIDITY_PATTERN.matcher(clause).find() && !isBidSecuritySection(sectionContext))) {
            Optional<ValueUnit> duration = extractDuration(clause);
            if (duration.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.TENDER_VALIDITY, clause,
                        duration.get().value(), duration.get().unit(), source, sectionContext));
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.TENDER_VALIDITY, clause, source, sectionContext,
                        "Tender validity mentioned without explicit duration"));
            }
        }

        if (PRE_BID_PATTERN.matcher(clause).find()) {
            emitDateOrTextCondition(BiddingConditionType.PRE_BID_MEETING, clause, source, sectionContext, out);
        }

        if (BID_OPENING_PATTERN.matcher(clause).find()
                && (extractDateTime(clause).isPresent() || !clause.toLowerCase(Locale.ROOT).contains("from bid opening"))) {
            emitDateOrTextCondition(BiddingConditionType.BID_OPENING_DATE, clause, source, sectionContext, out);
        }

        if (DOC_SUBMISSION_PATTERN.matcher(clause).find()) {
            out.add(buildTextCondition(
                    BiddingConditionType.DOCUMENT_SUBMISSION, clause, extractRightHandOrNull(clause),
                    source, sectionContext));
        }
    }

    private void extractCommercialConditions(
            String clause, SourceLocation source, String sectionContext, List<BiddingCondition> out) {
        if (PBG_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> pctOrAmount = extractPercentageFirstThenAmount(clause);
            String pbgValidity = extractPbgValidityNote(clause);
            String ctx = mergeContext(sectionContext, pbgValidity);
            if (pctOrAmount.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.PERFORMANCE_SECURITY, clause,
                        pctOrAmount.get().value(), pctOrAmount.get().unit(), source, ctx));
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.PERFORMANCE_SECURITY, clause, source, ctx,
                        "Performance security mentioned without explicit percentage or amount"));
            }
        }

        boolean isPaymentTermsClause = PAYMENT_TERMS_PATTERN.matcher(clause).find();
        if (isPaymentTermsClause) {
            String value = Optional.ofNullable(extractRightHandOrNull(clause)).orElse(clause);
            if (isExplicitMissingValue(value)) {
                out.add(BiddingCondition.missing(
                        BiddingConditionType.PAYMENT_TERMS, clause, source, sectionContext,
                        "Payment terms explicitly marked missing/not applicable"));
            } else if (isAmbiguousPlaceholder(value)) {
                out.add(BiddingCondition.ambiguous(
                        BiddingConditionType.PAYMENT_TERMS, clause, null, null, source, sectionContext,
                        "Payment terms marked as pending/TBD"));
            } else {
                out.add(BiddingCondition.extracted(
                        BiddingConditionType.PAYMENT_TERMS, clause, value, null, source, sectionContext));
            }
        } else if (ADVANCE_PAYMENT_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> pctOrAmount = extractPercentageFirstThenAmount(clause);
            if (pctOrAmount.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.ADVANCE_PAYMENT, clause,
                        pctOrAmount.get().value(), pctOrAmount.get().unit(), source, sectionContext));
            } else {
                out.add(buildTextCondition(
                        BiddingConditionType.ADVANCE_PAYMENT, clause, extractRightHandOrNull(clause),
                        source, sectionContext));
            }
        }

        boolean isRetentionClause = RETENTION_PATTERN.matcher(clause).find();
        if (isRetentionClause) {
            Optional<ValueUnit> pctOrAmount = extractPercentageFirstThenAmount(clause);
            if (pctOrAmount.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.RETENTION_MONEY, clause,
                        pctOrAmount.get().value(), pctOrAmount.get().unit(), source, sectionContext));
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.RETENTION_MONEY, clause, source, sectionContext,
                        "Retention money mentioned without explicit percentage or amount"));
            }
        }

        if (LD_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> pctOrAmount = extractPercentageFirstThenAmount(clause);
            String rateOrCap = extractRateCapContext(clause);
            String ctx = mergeContext(sectionContext, rateOrCap);
            if (pctOrAmount.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.LIQUIDATED_DAMAGES, clause,
                        pctOrAmount.get().value(), pctOrAmount.get().unit(), source, ctx));
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.LIQUIDATED_DAMAGES, clause, source, ctx,
                        "Liquidated damages mentioned without explicit rate or cap"));
            }
        }

        // Guard against "70% on delivery" inside a broad Payment Terms sentence.
        if (DELIVERY_PATTERN.matcher(clause).find() && !isPaymentTermsClause) {
            Optional<ValueUnit> duration = extractDuration(clause);
            Optional<String> date = extractDateTime(clause);
            if (duration.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.DELIVERY_PERIOD, clause,
                        duration.get().value(), duration.get().unit(), source, sectionContext));
            } else if (date.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.DELIVERY_PERIOD, clause, date.get(), null, source, sectionContext));
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.DELIVERY_PERIOD, clause, source, sectionContext,
                        "Delivery period mentioned without explicit duration or date"));
            }
        }

        // Guard against PBG clauses referencing "beyond warranty period" without defining warranty length.
        if (WARRANTY_PATTERN.matcher(clause).find() && !PBG_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> duration = extractDuration(clause);
            if (duration.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.WARRANTY_PERIOD, clause,
                        duration.get().value(), duration.get().unit(), source, sectionContext));
            } else {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.WARRANTY_PERIOD, clause, source, sectionContext,
                        "Warranty mentioned without explicit duration"));
            }
        }

        if (DLP_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> duration = extractDuration(clause);
            if (duration.isPresent()) {
                out.add(buildPossiblyAmbiguous(
                        BiddingConditionType.DEFECT_LIABILITY_PERIOD, clause,
                        duration.get().value(), duration.get().unit(), source, sectionContext));
            } else if (!isRetentionClause) {
                out.add(handleMissingOrUnvalued(
                        BiddingConditionType.DEFECT_LIABILITY_PERIOD, clause, source, sectionContext,
                        "Defect liability period mentioned without explicit duration"));
            }
        }
    }

    private void extractContractualConditions(
            String clause, SourceLocation source, String sectionContext, List<BiddingCondition> out) {
        if (INSPECTION_TESTING_PATTERN.matcher(clause).find()) {
            out.add(buildTextCondition(
                    BiddingConditionType.INSPECTION_TESTING, clause, extractRightHandOrNull(clause),
                    source, sectionContext));
        }

        String lower = clause.toLowerCase(Locale.ROOT);
        // Do not misclassify prior installation/commissioning experience requirements as contractual obligations.
        if (INSTALL_COMM_PATTERN.matcher(clause).find()
                && !lower.contains("experience")
                && !lower.contains("previous")
                && !lower.contains("track record")) {
            out.add(buildTextCondition(
                    BiddingConditionType.INSTALLATION_COMMISSIONING, clause,
                    extractRightHandOrNull(clause), source, sectionContext));
        }

        if (AFTER_SALES_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> duration = extractDuration(clause);
            out.add(duration.isPresent()
                    ? buildTextConditionWithValue(
                            BiddingConditionType.AFTER_SALES_MAINTENANCE, clause,
                            duration.get().value(), duration.get().unit(), source, sectionContext)
                    : buildTextCondition(
                            BiddingConditionType.AFTER_SALES_MAINTENANCE, clause,
                            extractRightHandOrNull(clause), source, sectionContext));
        }

        if (PENALTY_PATTERN.matcher(clause).find() && !LD_PATTERN.matcher(clause).find()) {
            Optional<ValueUnit> pctOrAmount = extractPercentageFirstThenAmount(clause);
            out.add(pctOrAmount.isPresent()
                    ? buildPossiblyAmbiguous(
                            BiddingConditionType.PENALTY_CONDITION, clause,
                            pctOrAmount.get().value(), pctOrAmount.get().unit(), source, sectionContext)
                    : buildTextCondition(
                            BiddingConditionType.PENALTY_CONDITION, clause,
                            extractRightHandOrNull(clause), source, sectionContext));
        }

        if (TERMINATION_PATTERN.matcher(clause).find()) {
            out.add(buildTextCondition(
                    BiddingConditionType.TERMINATION_CONDITION, clause,
                    extractRightHandOrNull(clause), source, sectionContext));
        }

        if (OTHER_CONTRACTUAL_PATTERN.matcher(clause).find()) {
            out.add(buildTextCondition(
                    BiddingConditionType.OTHER_CONTRACTUAL_OBLIGATION, clause,
                    extractRightHandOrNull(clause), source, sectionContext));
        }
    }

    private Optional<BiddingCondition> extractOtherOrUnresolved(
            String clause, SourceLocation source, String sectionContext) {
        if (OTHER_BIDDING_PATTERN.matcher(clause).find()) {
            return Optional.of(buildTextCondition(
                    BiddingConditionType.OTHER_CONDITION, clause, extractRightHandOrNull(clause),
                    source, sectionContext));
        }
        if (OBLIGATORY_BIDDER_CLAUSE.matcher(clause).find() && !isPurePumpTechnicalSpec(clause)) {
            return Optional.of(BiddingCondition.ambiguous(
                    BiddingConditionType.UNCLASSIFIED,
                    clause,
                    null,
                    null,
                    source,
                    sectionContext,
                    "Relevant bidder/contractual obligation could not be confidently classified into a standard category"));
        }
        return Optional.empty();
    }

    private void emitDateOrTextCondition(
            BiddingConditionType type,
            String clause,
            SourceLocation source,
            String sectionContext,
            List<BiddingCondition> out) {
        Optional<String> dateTime = extractDateTime(clause);
        if (dateTime.isPresent()) {
            out.add(buildPossiblyAmbiguous(type, clause, dateTime.get(), null, source, sectionContext));
        } else {
            out.add(handleMissingOrUnvalued(
                    type, clause, source, sectionContext,
                    type.displayName() + " mentioned without an explicit date or time"));
        }
    }

    private BiddingCondition buildPossiblyAmbiguous(
            BiddingConditionType type,
            String clause,
            String value,
            String unit,
            SourceLocation source,
            String context) {
        if (isAmbiguousPlaceholder(clause)) {
            return BiddingCondition.ambiguous(
                    type, clause, value, unit, source, context,
                    "Condition contains ambiguous or provisional qualifier");
        }
        return BiddingCondition.extracted(type, clause, value, unit, source, context);
    }

    private BiddingCondition buildTextCondition(
            BiddingConditionType type,
            String clause,
            String extractedValue,
            SourceLocation source,
            String context) {
        String rhs = extractRightHandOrNull(clause);
        if (rhs != null && isExplicitMissingValue(rhs)) {
            return BiddingCondition.missing(
                    type, clause, source, context, "Condition explicitly marked missing or not applicable");
        }
        if (isAmbiguousPlaceholder(clause)) {
            return BiddingCondition.ambiguous(
                    type, clause, null, null, source, context,
                    "Condition contains pending/TBD or discretionary wording");
        }
        return BiddingCondition.extracted(type, clause, extractedValue, null, source, context);
    }

    private BiddingCondition buildTextConditionWithValue(
            BiddingConditionType type,
            String clause,
            String value,
            String unit,
            SourceLocation source,
            String context) {
        if (isAmbiguousPlaceholder(clause)) {
            return BiddingCondition.ambiguous(
                    type, clause, value, unit, source, context,
                    "Condition contains pending/TBD or discretionary wording");
        }
        return BiddingCondition.extracted(type, clause, value, unit, source, context);
    }

    private BiddingCondition handleMissingOrUnvalued(
            BiddingConditionType type,
            String clause,
            SourceLocation source,
            String context,
            String ambiguousReason) {
        String rhs = extractRightHandOrNull(clause);
        if ((rhs != null && isExplicitMissingValue(rhs)) || isExplicitMissingClause(clause)) {
            return BiddingCondition.missing(
                    type, clause, source, context, "Condition explicitly marked as unstated or not applicable");
        }
        return BiddingCondition.ambiguous(
                type, clause, null, null, source, context, ambiguousReason);
    }

    private boolean isPurePumpTechnicalSpec(String clause) {
        if (BIDDING_CUE_WORDS.matcher(clause).find()) {
            return false;
        }
        return PUMP_TAG_PREFIX.matcher(clause).matches() || PURE_PUMP_TECH_LABEL.matcher(clause).matches();
    }

    private boolean isSentenceBoundary(String text, int periodIndex) {
        if (periodIndex + 1 >= text.length()) {
            return true;
        }
        char next = text.charAt(periodIndex + 1);
        if (!Character.isWhitespace(next)) {
            return false;
        }
        int nextNonWs = periodIndex + 1;
        while (nextNonWs < text.length() && Character.isWhitespace(text.charAt(nextNonWs))) {
            nextNonWs++;
        }
        if (nextNonWs >= text.length()) {
            return true;
        }
        char following = text.charAt(nextNonWs);
        if (!Character.isUpperCase(following) && !Character.isDigit(following)) {
            return false;
        }
        String precedingWord = extractWordBefore(text, periodIndex).toLowerCase(Locale.ROOT);
        return !SENTENCE_ABBREVIATIONS.contains(precedingWord)
                && !precedingWord.contains(".")
                && !precedingWord.matches("[a-z]");
    }

    private String extractWordBefore(String text, int index) {
        int start = index - 1;
        while (start >= 0 && (Character.isLetter(text.charAt(start)) || text.charAt(start) == '.')) {
            start--;
        }
        return text.substring(start + 1, index);
    }

    private void addIfNotBlank(List<String> clauses, StringBuilder sb) {
        String value = sb.toString().trim();
        if (!value.isEmpty()) {
            clauses.add(value);
        }
    }

    private Optional<ValueUnit> extractAmountOrPercentage(String clause) {
        Optional<ValueUnit> currency = extractCurrencyAmount(clause);
        if (currency.isPresent()) {
            return currency;
        }
        return extractPercentage(clause);
    }

    private Optional<ValueUnit> extractPercentageFirstThenAmount(String clause) {
        Optional<ValueUnit> pct = extractPercentage(clause);
        if (pct.isPresent()) {
            return pct;
        }
        return extractCurrencyAmount(clause);
    }

    private Optional<ValueUnit> extractCurrencyAmount(String clause) {
        Matcher prefixMatcher = CURRENCY_PREFIX_PATTERN.matcher(clause);
        if (prefixMatcher.find()) {
            String currency = prefixMatcher.group(1) != null ? prefixMatcher.group(1) : prefixMatcher.group(2);
            String value = prefixMatcher.group(3);
            String scale = prefixMatcher.group(4);
            String unit = scale != null && !scale.isBlank() ? currency + " " + scale.trim() : currency;
            return Optional.of(new ValueUnit(value, unit));
        }
        Matcher suffixMatcher = CURRENCY_SUFFIX_PATTERN.matcher(clause);
        if (suffixMatcher.find()) {
            String value = suffixMatcher.group(1);
            String scale = suffixMatcher.group(2);
            String currency = suffixMatcher.group(3);
            String unit = scale != null && !scale.isBlank() ? currency + " " + scale.trim() : currency;
            return Optional.of(new ValueUnit(value, unit));
        }
        return Optional.empty();
    }

    private Optional<ValueUnit> extractPercentage(String clause) {
        Matcher matcher = PERCENTAGE_PATTERN.matcher(clause);
        if (matcher.find()) {
            String rawUnit = matcher.group(2);
            String unit = "%".equals(rawUnit) ? "%" : rawUnit.trim();
            return Optional.of(new ValueUnit(matcher.group(1).trim(), unit));
        }
        return Optional.empty();
    }

    private Optional<ValueUnit> extractDuration(String clause) {
        Matcher matcher = DURATION_PATTERN.matcher(clause);
        if (matcher.find()) {
            return Optional.of(new ValueUnit(matcher.group(1).trim(), matcher.group(2).trim()));
        }
        return Optional.empty();
    }

    private Optional<String> extractDateTime(String clause) {
        Matcher matcher = DATE_TIME_PATTERN.matcher(clause);
        if (matcher.find()) {
            return Optional.of(matcher.group(1).trim());
        }
        return Optional.empty();
    }

    private String extractPeriodPhrase(String clause) {
        Matcher matcher = MULTI_YEAR_WINDOW_PATTERN.matcher(clause);
        return matcher.find() ? matcher.group(0).trim() : null;
    }

    private String extractPbgValidityNote(String clause) {
        Matcher matcher = Pattern.compile("(?i)\\bvalid\\s+(?:for|until)\\s+[^.;]{3,60}").matcher(clause);
        return matcher.find() ? matcher.group(0).trim() : null;
    }

    private String extractRateCapContext(String clause) {
        Matcher matcher = RATE_CAP_CONTEXT.matcher(clause);
        List<String> parts = new ArrayList<>();
        while (matcher.find()) {
            parts.add(matcher.group(1).trim());
        }
        return parts.isEmpty() ? null : String.join("; ", parts);
    }

    private String extractRightHandOrNull(String clause) {
        Matcher matcher = RIGHT_HAND_VALUE.matcher(clause);
        if (matcher.find()) {
            String rhs = matcher.group(1).trim();
            return rhs.isEmpty() ? null : rhs;
        }
        return null;
    }

    private boolean isExplicitMissingValue(String rhs) {
        return rhs != null && MISSING_VALUE_TEXT.matcher(rhs.trim()).matches();
    }

    private boolean isExplicitMissingClause(String clause) {
        return Pattern.compile("(?i)\\b(?:not\\s+specified|not\\s+applicable|not\\s+required|nil)\\b")
                .matcher(clause)
                .find();
    }

    private boolean isAmbiguousPlaceholder(String text) {
        return text != null && AMBIGUOUS_TEXT.matcher(text).find();
    }

    private boolean isBidSecuritySection(String sectionContext) {
        if (sectionContext == null) {
            return false;
        }
        String lower = sectionContext.toLowerCase(Locale.ROOT);
        return lower.contains("emd") || lower.contains("bid security") || lower.contains("earnest money");
    }

    private String mergeContext(String sectionContext, String detailContext) {
        if (sectionContext == null || sectionContext.isBlank()) {
            return detailContext;
        }
        if (detailContext == null || detailContext.isBlank()) {
            return sectionContext;
        }
        return sectionContext + " | " + detailContext;
    }

    private record ValueUnit(String value, String unit) {
    }
}
