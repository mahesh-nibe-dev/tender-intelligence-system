package com.tis.tenderintelligence.normalizer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WhitespaceNormalizerTest {

    private final WhitespaceNormalizer normalizer = new WhitespaceNormalizer();

    @Test
    void normalizesSpacesTabsLeadingTrailingAndNonBreakingSpaces() {
        String raw = "  \u00A0 Pump\t\tFlow   Rate  :   150\u00A0GPM \t ";

        String result = normalizer.normalize(raw);

        assertThat(result).isEqualTo("Pump Flow Rate: 150 GPM");
    }

    @Test
    void normalizesCrlfAndRepeatedBlankLinesWhilePreservingParagraphBoundaries() {
        String raw = "Section 1: Technical\r\n  Line A  \r\n\r\n\r\n\r\nSection 2: Bidding\r  Line B  ";

        String result = normalizer.normalize(raw);

        assertThat(result).isEqualTo("Section 1: Technical\nLine A\n\nSection 2: Bidding\nLine B");
    }

    @Test
    void stripsInvisibleZeroWidthCharacters() {
        String raw = "\uFEFFPump\u200B Capacity:\u200C 100\u200D m³/h\u2060";

        String result = normalizer.normalize(raw);

        assertThat(result).isEqualTo("Pump Capacity: 100 m³/h");
    }

    @Test
    void appliesNfcUnicodeNormalizationAndPreservesMeaningfulSymbols() {
        String decomposed = "Re\u0301sume\u0301 25 °C ± 2 °C, 50 µm, ≤ 16 bar, ≥ 10 m³, 2 × 400 Ω, ₹ 50000";

        String result = normalizer.normalize(decomposed);

        assertThat(result).isEqualTo("Résume\u0301".replace("e\u0301", "é")
                + " 25 °C ± 2 °C, 50 µm, ≤ 16 bar, ≥ 10 m³, 2 × 400 Ω, ₹ 50000");
        assertThat(result).contains("°C", "µm", "±", "≤", "≥", "×", "m³", "Ω", "₹");
    }

    @Test
    void handlesNullBlankAndIsIdempotent() {
        assertThat(normalizer.normalize(null)).isEmpty();
        assertThat(normalizer.normalize("   \t\r\n  ")).isEmpty();

        String input = "  Flow :   100   m³/h \r\n\r\n\r\n  Head : 45 m  ";
        String once = normalizer.normalize(input);
        String twice = normalizer.normalize(once);

        assertThat(twice).isEqualTo(once);
    }
}
