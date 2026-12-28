package dev.logscrubber;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {

    public static void main(String[] args) {
        CliConfig config;
        try {
            config = CliConfig.parse(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            printUsage(System.err);
            System.exit(1);
            return;
        }

        if (config.helpRequested()) {
            printUsage(System.out);
            System.exit(0);
            return;
        }

        LogScrubberService service = new LogScrubberService();
        ReportFormatter formatter = new ReportFormatter();

        try {
            LogSummary summary = service.scrubFile(config.inputPath(), config.level());
            String report = formatter.format(summary);
            writeOutput(config, report);
        } catch (IOException e) {
            System.err.println("I/O error: " + e.getMessage());
            System.exit(1);
        }
    }

    private static void writeOutput(CliConfig config, String report) throws IOException {
        if (config.outputPath().isPresent()) {
            Path outPath = Path.of(config.outputPath().get());
            if (outPath.getParent() != null) {
                Files.createDirectories(outPath.getParent());
            }
            Files.writeString(outPath, report);
            System.out.println("Report written to: " + outPath);
        } else {
            System.out.print(report);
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
