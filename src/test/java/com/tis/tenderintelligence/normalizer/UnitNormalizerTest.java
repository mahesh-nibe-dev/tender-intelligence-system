package com.tis.tenderintelligence.normalizer;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UnitNormalizerTest {

    private final UnitNormalizer normalizer = new UnitNormalizer();

    @Test
    void normalizesUnambiguousPumpAndOperatingUnits() {
        assertThat(normalizer.normalize("Motor: 37 KW / 37 K.W.")).isEqualTo("Motor: 37 kW / 37 kW");
        assertThat(normalizer.normalize("Drive: 50 hp / 50 H.P.")).isEqualTo("Drive: 50 HP / 50 HP");
        assertThat(normalizer.normalize("Flow: 150 gpm / 150 G.P.M.")).isEqualTo("Flow: 150 GPM / 150 GPM");
        assertThat(normalizer.normalize("Flow: 100 M3/Hr / 100 m³/hr / 100 m3/h"))
                .isEqualTo("Flow: 100 m³/h / 100 m³/h / 100 m³/h");
        assertThat(normalizer.normalize("Pressure: 16 BAR / 150 psi / 150 P.S.I."))
                .isEqualTo("Pressure: 16 bar / 150 PSI / 150 PSI");
        assertThat(normalizer.normalize("Speed: 2900 RPM / 1450 R.P.M."))
                .isEqualTo("Speed: 2900 rpm / 1450 rpm");
        assertThat(normalizer.normalize("Temp: 85 Deg C / 85 deg. c / 85 ° C / 85 ℃"))
                .isEqualTo("Temp: 85 °C / 85 °C / 85 °C / 85 °C");
    }

    @Test
    void doesNotConvertPhysicalUnitsOrCorruptProseWords() {
        assertThat(normalizer.normalize("150 GPM")).isEqualTo("150 GPM");
        assertThat(normalizer.normalize("16 bar")).isEqualTo("16 bar");
        assertThat(normalizer.normalize("37 kW")).isEqualTo("37 kW");
        assertThat(normalizer.normalize("BAR CHART item3/h http://example.com"))
                .isEqualTo("BAR CHART item3/h http://example.com");
    }

    @Test
    void preservesNumericalPrecisionLeadingZerosNegativeValuesAndRanges() {
        assertThat(normalizer.normalize("007.50 KW")).isEqualTo("007.50 kW");
        assertThat(normalizer.normalize("0.0045 m3/hr")).isEqualTo("0.0045 m³/h");
        assertThat(normalizer.normalize("-15.5 Deg C and -0.8 BAR")).isEqualTo("-15.5 °C and -0.8 bar");
        assertThat(normalizer.normalize("15-85 °C and 15–85 Deg C")).isEqualTo("15-85 °C and 15–85 °C");
        assertThat(normalizer.normalize("100/120")).isEqualTo("100/120");
    }

    @Test
    void handlesNullEmptyAndIsIdempotent() {
        assertThat(normalizer.normalize(null)).isEmpty();
        assertThat(normalizer.normalize("")).isEmpty();

        String sample = "150 GPM, 37 KW, 16 BAR, 2900 RPM, 15-85 Deg C, 100 M3/Hr";
        String once = normalizer.normalize(sample);
        String twice = normalizer.normalize(once);

        assertThat(twice).isEqualTo(once);
    }
}
