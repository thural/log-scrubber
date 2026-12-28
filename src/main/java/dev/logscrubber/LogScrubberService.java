package dev.logscrubber;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class LogScrubberService {

    private final LogParser parser = new LogParser();
    private final SensitiveDataMasker masker = new SensitiveDataMasker();

    public LogSummary scrubFile(String inputFilePath, FilterLevel filterLevel) throws IOException {
        Path path = Path.of(inputFilePath);

        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new NoSuchFileException(inputFilePath);
        }

        if (!Files.isReadable(path)) {
            throw new IOException("File is not readable: " + path);
        }

        long totalLines = 0;
        long warnCount = 0;
        long errorCount = 0;
        List<String> matchedLines = new ArrayList<>();
        List<Duration> errorGaps = new ArrayList<>();
        Instant previousErrorTimestamp = null;

        try (Stream<String> lines = Files.lines(path)) {
            for (String rawLine : (Iterable<String>) lines::iterator) {
                totalLines++;
                LogParser.ParsedLogLine parsed = parser.parse(rawLine);
                String severity = parsed.severity();

                if ("WARN".equals(severity)) {
                    warnCount++;
                } else if ("ERROR".equals(severity)) {
                    errorCount++;

                    if (parsed.timestamp().isPresent()) {
                        Instant currentTimestamp = parsed.timestamp().get();
                        if (previousErrorTimestamp != null) {
                            errorGaps.add(Duration.between(previousErrorTimestamp, currentTimestamp));
                        }
                        previousErrorTimestamp = currentTimestamp;
                    }
                }

                if (matchesFilter(severity, filterLevel)) {
                    matchedLines.add(masker.mask(rawLine));
                }
            }
        }

        return new LogSummary(totalLines, warnCount, errorCount, matchedLines, errorGaps);
    }

    private boolean matchesFilter(String severity, FilterLevel filterLevel) {
        return switch (filterLevel) {
            case ERROR -> "ERROR".equals(severity);
            case WARN -> "ERROR".equals(severity) || "WARN".equals(severity);
            case ALL -> true;
        };
    }
}
