package dev.logscrubber;

import java.time.Duration;
import java.util.List;

public record LogSummary(
        long totalLines,
        long warnCount,
        long errorCount,
        List<String> matchedLines,
        List<Duration> errorGaps
) {
    public LogSummary {
        matchedLines = List.copyOf(matchedLines);
        errorGaps = List.copyOf(errorGaps);
    }
}
