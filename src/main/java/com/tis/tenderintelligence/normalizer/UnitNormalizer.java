package com.tis.tenderintelligence.normalizer;

import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class UnitNormalizer {

    private static final Pattern CUBIC_METERS_PER_HOUR =
            Pattern.compile("(?<![\\p{L}\\p{N}])m[3³]\\s*/\\s*hr?s?(?![\\p{L}\\p{N}])", Pattern.CASE_INSENSITIVE);
    private static final Pattern KILOWATT =
            Pattern.compile("(?<![\\p{L}\\p{N}])(?:[Kk]\\.[Ww]\\.?|[Kk][Ww])(?![\\p{L}\\p{N}])");
    private static final Pattern HORSEPOWER =
            Pattern.compile("(?<![\\p{L}\\p{N}])(?:[Hh]\\.[Pp]\\.?|[Hh][Pp])(?![\\p{L}\\p{N}])");
    private static final Pattern GALLONS_PER_MINUTE =
            Pattern.compile("(?<![\\p{L}\\p{N}])(?:[Gg]\\.[Pp]\\.[Mm]\\.?|[Gg][Pp][Mm])(?![\\p{L}\\p{N}])");
    private static final Pattern POUNDS_PER_SQ_INCH =
            Pattern.compile("(?<![\\p{L}\\p{N}])(?:[Pp]\\.[Ss]\\.[Ii]\\.?|[Pp][Ss][Ii])(?![\\p{L}\\p{N}])");
    private static final Pattern REVOLUTIONS_PER_MINUTE =
            Pattern.compile("(?<![\\p{L}\\p{N}])(?:[Rr]\\.[Pp]\\.[Mm]\\.?|[Rr][Pp][Mm])(?![\\p{L}\\p{N}])");
    private static final Pattern DEGREES_CELSIUS =
            Pattern.compile("(?:℃|°\\s*[Cc]|(?<![\\p{L}\\p{N}])[Dd][Ee][Gg]\\.?\\s*[Cc](?![\\p{L}\\p{N}]))");
    private static final Pattern BAR_UNIT =
            Pattern.compile("(?<=\\d\\s{0,2}|[(/])bar(?![\\p{L}\\p{N}])", Pattern.CASE_INSENSITIVE);

    public String normalize(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }

        String text = CUBIC_METERS_PER_HOUR.matcher(input).replaceAll("m³/h");
        text = KILOWATT.matcher(text).replaceAll("kW");
        text = HORSEPOWER.matcher(text).replaceAll("HP");
        text = GALLONS_PER_MINUTE.matcher(text).replaceAll("GPM");
        text = POUNDS_PER_SQ_INCH.matcher(text).replaceAll("PSI");
        text = REVOLUTIONS_PER_MINUTE.matcher(text).replaceAll("rpm");
        text = DEGREES_CELSIUS.matcher(text).replaceAll("°C");
        text = BAR_UNIT.matcher(text).replaceAll("bar");
        return text;
    }
}
