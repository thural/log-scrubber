package dev.logscrubber;

import java.io.IOException;
import java.io.PrintStream;

public class Main {

    public static void main(String[] args) {
        if (args.length == 0) {
            printUsage(System.err);
            System.exit(1);
        }

        FilterLevel level = FilterLevel.WARN;
        String outputPath = null;
        String inputPath = null;

        for (String arg : args) {
            switch (arg) {
                case "--help", "-h" -> {
                    printUsage(System.out);
                    System.exit(0);
                }
                case String s when s.startsWith("--level=") -> {
                    String rawLevel = s.substring("--level=".length()).toUpperCase();
                    try {
                        level = FilterLevel.valueOf(rawLevel);
                    } catch (IllegalArgumentException e) {
                        System.err.println("Invalid filter level: " + rawLevel + ". Expected: ERROR, WARN, or ALL.");
                        System.exit(1);
                    }
                }
                case String s when s.startsWith("--out=") -> {
                    String value = s.substring("--out=".length());
                    if (value.isEmpty()) {
                        System.err.println("Error: --out= requires a non-empty file path.");
                        System.exit(1);
                    }
                    outputPath = value;
                }
                case String s when s.startsWith("--") -> {
                    System.err.println("Unknown option: " + s);
                    System.exit(1);
                }
                default -> inputPath = arg;
            }
        }

        if (inputPath == null) {
            System.err.println("Error: Missing input file path.");
            printUsage(System.err);
            System.exit(1);
        }

        LogScrubberService service = new LogScrubberService();
        try {
            LogSummary summary = service.scrubFile(inputPath, level);

            summary.matchedLines().forEach(System.out::println);

            System.out.println("\n--- Summary ---");
            System.out.println("Total lines : " + summary.totalLines());
            System.out.println("WARN count  : " + summary.warnCount());
            System.out.println("ERROR count : " + summary.errorCount());
            System.out.println("Error gaps  : " + summary.errorGaps());
        } catch (IOException e) {
            System.err.println("Error reading file: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void printUsage(PrintStream out) {
        out.println("Usage: java dev.logscrubber.Main [OPTIONS] <input-file>");
        out.println("Options:");
        out.println("  --level=<ERROR|WARN|ALL>   Set minimum log level (default: WARN)");
        out.println("  --out=<path>               Write scrubbed output to file");
        out.println("  -h, --help                 Show this help message");
    }
}
