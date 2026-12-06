package com.tis.tenderintelligence.model;

/**
 * Fine-grained provisional bidding condition types mapped to top-level categories.
 * Single-valued types detect conflicting values across document sections, whereas
 * multi-valued types allow multiple distinct requirements to coexist without false conflicts.
 */
public enum BiddingConditionType {

    // A. Bid Security
    EMD(BiddingConditionCategory.BID_SECURITY, "Earnest Money Deposit (EMD)", true),
    BID_SECURITY_VALIDITY(BiddingConditionCategory.BID_SECURITY, "Bid Security Validity", true),
    BID_SECURITY_EXEMPTION(BiddingConditionCategory.BID_SECURITY, "Bid Security Exemption", false),
    BANK_GUARANTEE(BiddingConditionCategory.BID_SECURITY, "Bank Guarantee Requirement", false),

    // B. Financial Eligibility
    ANNUAL_TURNOVER(BiddingConditionCategory.FINANCIAL_ELIGIBILITY, "Annual Turnover", true),
    NET_WORTH(BiddingConditionCategory.FINANCIAL_ELIGIBILITY, "Net Worth", true),
    PROFITABILITY(BiddingConditionCategory.FINANCIAL_ELIGIBILITY, "Profitability Requirement", false),
    AUDITED_FINANCIAL_STATEMENTS(
            BiddingConditionCategory.FINANCIAL_ELIGIBILITY, "Audited Financial Statements", false),

    // C. Experience and Qualification
    YEARS_OF_EXPERIENCE(BiddingConditionCategory.EXPERIENCE_QUALIFICATION, "Minimum Years of Experience", true),
    SIMILAR_WORK_EXPERIENCE(BiddingConditionCategory.EXPERIENCE_QUALIFICATION, "Similar Work Experience", false),
    COMPLETED_PROJECTS(BiddingConditionCategory.EXPERIENCE_QUALIFICATION, "Completed Projects / Value", false),
    CUSTOMER_REFERENCES(BiddingConditionCategory.EXPERIENCE_QUALIFICATION, "Customer References", false),

    // D. Technical and Statutory Eligibility
    ISO_CERTIFICATION(BiddingConditionCategory.TECHNICAL_STATUTORY_ELIGIBILITY, "ISO Certification", false),
    QUALITY_PRODUCT_CERTIFICATION(
            BiddingConditionCategory.TECHNICAL_STATUTORY_ELIGIBILITY, "Quality / Product Certification", false),
    OEM_AUTHORIZATION(
            BiddingConditionCategory.TECHNICAL_STATUTORY_ELIGIBILITY, "Manufacturer / OEM Authorization", false),
    GST_REGISTRATION(BiddingConditionCategory.TECHNICAL_STATUTORY_ELIGIBILITY, "GST Registration", false),
    PAN_REGISTRATION(BiddingConditionCategory.TECHNICAL_STATUTORY_ELIGIBILITY, "PAN Registration", false),
    STATUTORY_REGISTRATION(
            BiddingConditionCategory.TECHNICAL_STATUTORY_ELIGIBILITY, "Statutory Registration", false),

    // E. Submission and Deadline Conditions
    BID_SUBMISSION_DEADLINE(BiddingConditionCategory.SUBMISSION_DEADLINE, "Bid Submission Deadline", true),
    TECHNICAL_BID_SUBMISSION(BiddingConditionCategory.SUBMISSION_DEADLINE, "Technical Bid Submission", true),
    FINANCIAL_BID_SUBMISSION(BiddingConditionCategory.SUBMISSION_DEADLINE, "Financial Bid Submission", true),
    TENDER_VALIDITY(BiddingConditionCategory.SUBMISSION_DEADLINE, "Tender Validity Period", true),
    PRE_BID_MEETING(BiddingConditionCategory.SUBMISSION_DEADLINE, "Pre-Bid Meeting Date", true),
    BID_OPENING_DATE(BiddingConditionCategory.SUBMISSION_DEADLINE, "Bid Opening Date", true),
    DOCUMENT_SUBMISSION(BiddingConditionCategory.SUBMISSION_DEADLINE, "Document Submission Requirement", false),

    // F. Commercial Conditions
    PAYMENT_TERMS(BiddingConditionCategory.COMMERCIAL_CONDITIONS, "Payment Terms", true),
    ADVANCE_PAYMENT(BiddingConditionCategory.COMMERCIAL_CONDITIONS, "Advance Payment", true),
    RETENTION_MONEY(BiddingConditionCategory.COMMERCIAL_CONDITIONS, "Retention Money", true),
    LIQUIDATED_DAMAGES(BiddingConditionCategory.COMMERCIAL_CONDITIONS, "Liquidated Damages", true),
    PERFORMANCE_SECURITY(BiddingConditionCategory.COMMERCIAL_CONDITIONS, "Performance Security / PBG", true),
    DELIVERY_PERIOD(BiddingConditionCategory.COMMERCIAL_CONDITIONS, "Delivery Period", true),
    WARRANTY_PERIOD(BiddingConditionCategory.COMMERCIAL_CONDITIONS, "Warranty Period", true),
    DEFECT_LIABILITY_PERIOD(BiddingConditionCategory.COMMERCIAL_CONDITIONS, "Defect Liability Period", true),

    // G. Contractual Conditions
    INSPECTION_TESTING(
            BiddingConditionCategory.CONTRACTUAL_CONDITIONS, "Inspection & Testing", false),
    INSTALLATION_COMMISSIONING(
            BiddingConditionCategory.CONTRACTUAL_CONDITIONS, "Installation & Commissioning", false),
    AFTER_SALES_MAINTENANCE(
            BiddingConditionCategory.CONTRACTUAL_CONDITIONS, "After-Sales Support & Maintenance", false),
    PENALTY_CONDITION(
            BiddingConditionCategory.CONTRACTUAL_CONDITIONS, "Penalty Condition", false),
    TERMINATION_CONDITION(
            BiddingConditionCategory.CONTRACTUAL_CONDITIONS, "Termination Condition", false),
    OTHER_CONTRACTUAL_OBLIGATION(
            BiddingConditionCategory.CONTRACTUAL_CONDITIONS, "Contractual Obligation", false),

    // H. Other / Unclassified
    OTHER_CONDITION(BiddingConditionCategory.OTHER_BIDDING_CONDITIONS, "Other Bidding Condition", false),
    UNCLASSIFIED(BiddingConditionCategory.OTHER_BIDDING_CONDITIONS, "Unclassified Bidding Condition", false);

    private final BiddingConditionCategory category;
    private final String displayName;
    private final boolean singleValued;

    BiddingConditionType(BiddingConditionCategory category, String displayName, boolean singleValued) {
        this.category = category;
        this.displayName = displayName;
        this.singleValued = singleValued;
    }

    public BiddingConditionCategory category() {
        return category;
    }

    public String displayName() {
        return displayName;
    }

    public boolean singleValued() {
        return singleValued;
    }
}
