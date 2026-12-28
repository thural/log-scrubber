package dev.logscrubber;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

public class ReportFormatter {

    public String format(LogSummary summary) {
        StringBuilder sb = new StringBuilder();

        sb.append("=== Log Scrubber Report ===\n");
        sb.append("Total lines scanned : ").append(summary.totalLines()).append("\n");
        sb.append("WARN count          : ").append(summary.warnCount()).append("\n");
        sb.append("ERROR count         : ").append(summary.errorCount()).append("\n");
        sb.append("Error time gaps     : ").append(formatGaps(summary.errorGaps())).append("\n");
        sb.append("\n=== Sanitized Log Lines ===\n");

        if (summary.matchedLines().isEmpty()) {
            sb.append("(none)\n");
        } else {
            for (String line : summary.matchedLines()) {
                sb.append(line).append("\n");
            }
        }

        return sb.toString();
    }

    private String formatGaps(List<Duration> gaps) {
        if (gaps.isEmpty()) {
            return "none";
        }
        return gaps.stream()
                .map(this::formatDuration)
                .collect(Collectors.joining(", "));
    }

    private String formatDuration(Duration duration) {
        long minutes = duration.toMinutes();
        double seconds = duration.toMillisPart() / 1000.0 + duration.toSecondsPart();

        if (minutes > 0) {
            return String.format("%dm %.2fs", minutes, seconds);
        }
        return String.format("%.2fs", seconds);
    }
}
