package com.tis.tenderintelligence.normalizer;

import java.text.Normalizer;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

@Component
public class WhitespaceNormalizer {

    private static final Pattern INVISIBLE_CHARS =
            Pattern.compile("[\\u200B\\u200C\\u200D\\u2060\\uFEFF]");
    private static final Pattern UNICODE_SPACES =
            Pattern.compile("[\\u00A0\\u2000-\\u200A\\u202F\\u205F\\u3000]");
    private static final Pattern HORIZONTAL_WHITESPACE =
            Pattern.compile("[ \\t]+");
    private static final Pattern SPACE_BEFORE_PUNCTUATION =
            Pattern.compile("(?<=[\\p{L}\\p{N})%]) +([,:;])(?= |\\n|$)");
    private static final Pattern EXCESS_BLANK_LINES =
            Pattern.compile("\\n{3,}");

    public String normalize(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }

        String text = Normalizer.normalize(input, Normalizer.Form.NFC);
        text = INVISIBLE_CHARS.matcher(text).replaceAll("");
        text = UNICODE_SPACES.matcher(text).replaceAll(" ");
        text = text.replace("\r\n", "\n").replace('\r', '\n');

        String[] rawLines = text.split("\n", -1);
        StringBuilder cleaned = new StringBuilder(text.length());
        for (int i = 0; i < rawLines.length; i++) {
            String line = HORIZONTAL_WHITESPACE.matcher(rawLines[i]).replaceAll(" ").trim();
            line = SPACE_BEFORE_PUNCTUATION.matcher(line).replaceAll("$1");
            if (i > 0) {
                cleaned.append('\n');
            }
            cleaned.append(line);
        }

        String collapsed = EXCESS_BLANK_LINES.matcher(cleaned.toString()).replaceAll("\n\n");
        return collapsed.trim();
    }
}
