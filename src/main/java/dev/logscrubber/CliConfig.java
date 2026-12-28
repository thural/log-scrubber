package dev.logscrubber;

import java.util.Optional;

public record CliConfig(
        boolean helpRequested,
        FilterLevel level,
        String inputPath,
        Optional<String> outputPath
) {
    public static CliConfig parse(String[] args) {
        if (args == null || args.length == 0) {
            throw new IllegalArgumentException("Missing arguments.");
        }

        FilterLevel level = FilterLevel.WARN;
        String outputPath = null;
        String inputPath = null;

        for (String arg : args) {
            switch (arg) {
                case "--help", "-h" -> {
                    return new CliConfig(true, level, null, Optional.empty());
                }
                case String s when s.startsWith("--level=") -> {
                    String rawLevel = s.substring("--level=".length()).toUpperCase();
                    try {
                        level = FilterLevel.valueOf(rawLevel);
                    } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException(
                                "Invalid filter level: " + rawLevel + ". Expected: ERROR, WARN, or ALL."
                        );
                    }
                }
                case String s when s.startsWith("--out=") -> {
                    String value = s.substring("--out=".length());
                    if (value.isEmpty()) {
                        throw new IllegalArgumentException("--out= requires a non-empty file path.");
                    }
                    outputPath = value;
                }
                case String s when s.startsWith("--") -> {
                    throw new IllegalArgumentException("Unknown option: " + s);
                }
                default -> inputPath = arg;
            }
        }

        if (inputPath == null) {
            throw new IllegalArgumentException("Missing input file path.");
        }

        return new CliConfig(false, level, inputPath, Optional.ofNullable(outputPath));
    }
}
