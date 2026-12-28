package dev.logscrubber;


import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.Set;

public class LogParser {

    private static final Set<String> KNOWN_SEVERITIES = Set.of("ERROR", "WARN", "INFO", "DEBUG");

    public record ParsedLogLine(
            Optional<Instant> timestamp,
            String severity,
            String rawLine
    ) {}

    public ParsedLogLine parse(String line) {
        if (line == null || line.isBlank() || Character.isWhitespace(line.charAt(0))) {
            return new ParsedLogLine(Optional.empty(), "UNKNOWN", line != null ? line : "");
        }

        String[] parts = line.split("\\s+", 3);
        Optional<Instant> timestamp = parseTimestamp(parts[0]);
        String severity = extractSeverity(parts, line);

        return new ParsedLogLine(timestamp, severity, line);
    }

    private Optional<Instant> parseTimestamp(String token) {
        try {
            return Optional.of(Instant.parse(token));
        } catch (DateTimeParseException e) {
            return Optional.empty();
        }
    }

    private String extractSeverity(String[] parts, String rawLine) {
        // Standard format: <timestamp> <SEVERITY> <message>
        if (parts.length >= 2) {
            String candidate = parts[1].toUpperCase();
            if (KNOWN_SEVERITIES.contains(candidate)) {
                return candidate;
            }
        }

        // Fallback check in case severity appears without a leading timestamp
        for (String level : KNOWN_SEVERITIES) {
            if (rawLine.contains(level)) {
                return level;
            }
        }

        return "UNKNOWN";
    }
}

