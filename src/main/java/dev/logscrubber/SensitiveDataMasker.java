package dev.logscrubber;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SensitiveDataMasker {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "\\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}\\b"
    );

    private static final Pattern JWT_PATTERN = Pattern.compile(
            "\\beyJ[A-Za-z0-9_-]*\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\b"
    );

    private static final Pattern CARD_PATTERN = Pattern.compile(
            "(?<!\\d)(?:\\d{4}[- ]?){3}\\d{4}(?!\\d)"
    );

    public String mask(String input) {
        if (input == null || input.isBlank()) {
            return input;
        }

        String result = replaceAll(input, JWT_PATTERN, "[REDACTED_JWT]");
        result = replaceAll(result, EMAIL_PATTERN, "[REDACTED_EMAIL]");
        result = replaceAll(result, CARD_PATTERN, "[REDACTED_CARD]");

        return result;
    }

    private String replaceAll(String input, Pattern pattern, String replacement) {
        Matcher matcher = pattern.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}

