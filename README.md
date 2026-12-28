# log-scrubber

A lightweight Java CLI utility for inspecting, filtering, and sanitizing application log files with zero external dependencies. It is built with pure Java SE 21 (`java.nio.file`, `java.time`, `Optional`, `Stream`, and pre-compiled regex patterns) and requires only the JDK (`javac` and `java`) to build and run.

## Features

- **Lazy file streaming:** Reads log files line-by-line with `Files.lines`, so the entire file is never loaded into memory.
- **Severity filtering:** Includes log entries at or above a configurable threshold (`ERROR`, `WARN`, or `ALL`).
- **Summary report:** Counts total lines, `WARN` entries, and `ERROR` entries across the whole input file.
- **Error gap analysis:** Parses ISO-8601 timestamps with `Optional<Instant>` and calculates the elapsed time between consecutive `ERROR` events that have valid timestamps.
- **PII redaction:** Replaces email addresses, JWT tokens, and 16-digit credit card numbers in emitted log lines with `[REDACTED_*]` placeholders.
- **Flexible output:** Prints the formatted report to `stdout` or writes it to a file with `--out=<path>`, creating parent directories automatically.

## Project Structure

```text
log-scrubber/
├── .gitignore
├── README.md
├── fixtures/
│   └── sample.log
└── src/
    └── main/
        └── java/
            └── dev/
                └── logscrubber/
                    ├── CliConfig.java
                    ├── FilterLevel.java
                    ├── LogParser.java
                    ├── LogScrubberService.java
                    ├── LogSummary.java
                    ├── Main.java
                    ├── ReportFormatter.java
                    └── SensitiveDataMasker.java
```

IDE metadata (`.idea/`, `log-scrubber.iml`) may exist in a local checkout but is ignored by Git and not part of the build.

### Source Overview

| File | Responsibility |
| --- | --- |
| `Main.java` | CLI entry point; parses arguments, invokes the service and formatter, writes output, and maps errors to exit code `1`. |
| `CliConfig.java` | Parses CLI arguments into an immutable `CliConfig` record (`helpRequested`, `level`, `inputPath`, `outputPath`). |
| `FilterLevel.java` | Enum of supported filter levels: `ERROR`, `WARN`, and `ALL`. |
| `LogParser.java` | Splits each line into `<timestamp> <severity> <message>`, parses ISO-8601 `Instant` timestamps, and identifies severities. |
| `LogScrubberService.java` | Validates the input file, streams lines, accumulates counts and error gaps, applies the filter, and masks matched lines. |
| `LogSummary.java` | Immutable record holding total line count, `WARN`/`ERROR` counts, matched masked lines, and error gaps. |
| `ReportFormatter.java` | Formats a `LogSummary` into the text report, including elapsed error gaps. |
| `SensitiveDataMasker.java` | Regex-based redaction of JWT tokens, email addresses, and credit card numbers. |

## Requirements

- Java SE 21 or newer (`javac` and `java` available on `PATH`)

## Build & Package

Compile the source files and package an executable JAR:

```bash
mkdir -p target/classes
javac -d target/classes src/main/java/dev/logscrubber/*.java
jar --create --file target/log-scrubber.jar --main-class dev.logscrubber.Main -C target/classes .
```

`target/` is ignored by Git.

## Usage

```bash
java -jar target/log-scrubber.jar [OPTIONS] <input-file>
```

### Options

| Option | Description |
| --- | --- |
| `--level=<ERROR\|WARN\|ALL>` | Minimum log severity to include in the sanitized lines section (default: `WARN`). Case-insensitive. |
| `--out=<path>` | Write the formatted report to `<path>` instead of `stdout`. Parent directories are created automatically. |
| `-h`, `--help` | Display usage instructions and exit with status `0`. |

### Exit Codes

- `0` — Successful run (report printed to `stdout` or written to `--out=<path>`), or help requested with `-h`/`--help`.
- `1` — Invalid CLI arguments/options, missing input file path, an input file that does not exist or is not a readable regular file, or an I/O error while writing the report. Error details are printed to `stderr`.

### Filtering Behavior

- `ERROR`: emits only lines parsed as `ERROR`.
- `WARN` (default): emits lines parsed as `WARN` or `ERROR`.
- `ALL`: emits every line, including `INFO`, `DEBUG`, malformed, and `UNKNOWN` lines.

Summary counts (`WARN count`, `ERROR count`) and error time gaps are always computed from the entire input file, regardless of the selected filter level. Redaction is applied only to lines emitted in the report; the input file is never modified.

### Input Format and Parsing

Log lines are expected to follow the format:

```text
<ISO-8601 timestamp> <SEVERITY> <message>
```

For example:

```text
2026-12-28T08:01:05.300Z ERROR [http-nio-8080-exec-3] Payment declined
```

- The first whitespace-delimited token is parsed with `Instant.parse(...)` (for example, `2026-12-28T08:01:05.300Z`). An unparseable timestamp becomes `Optional.empty()`.
- The second token is matched case-insensitively against known severities: `ERROR`, `WARN`, `INFO`, and `DEBUG`.
- If the second token is not a known severity, the parser falls back to checking whether the raw line contains one of those severity names and otherwise classifies the line as `UNKNOWN`.
- Blank lines and lines beginning with whitespace are classified as `UNKNOWN` without timestamp parsing.
- Malformed lines, continuation/stack-trace lines, and lines without a timestamp never abort processing; they are handled safely as `UNKNOWN` (or by the severity fallback above) and included only under `--level=ALL` unless they happen to contain a recognized severity token.

### PII Redaction

Matching lines are sanitized in this order using pre-compiled regex patterns:

| Sensitive data | Pattern summary | Replacement |
| --- | --- | --- |
| JWT token | `eyJ...` followed by two dot-separated Base64URL-style segments | `[REDACTED_JWT]` |
| Email address | Standard `local@domain.tld` form | `[REDACTED_EMAIL]` |
| Credit card number | 16 digits with optional groups of four separated by spaces or hyphens (e.g., `4532-1234-5678-9010` or `4532123456789010`) | `[REDACTED_CARD]` |

### Report Format

Reports contain a summary header followed by the sanitized matched lines. Running the default command against the sample fixture:

```bash
java -jar target/log-scrubber.jar fixtures/sample.log
```

produces:

```text
=== Log Scrubber Report ===
Total lines scanned : 7
WARN count          : 1
ERROR count         : 3
Error time gaps     : 0.85s, 3m 35.10s

=== Sanitized Log Lines ===
2026-12-28T08:01:02.010Z WARN [http-nio-8080-exec-2] Slow query detected (420ms) for user [REDACTED_EMAIL] 
2026-12-28T08:01:05.300Z ERROR [http-nio-8080-exec-3] Payment declined for card [REDACTED_CARD] (user: [REDACTED_EMAIL]) 
2026-12-28T08:01:06.150Z ERROR [http-nio-8080-exec-4] Token validation failed: Bearer [REDACTED_JWT]\_adQssw5c MALFORMED\_LINE\_WITHOUT\_TIMESTAMP DEBUG raw payload dump: card=[REDACTED_CARD] 2026-12-28T08:04:40.000Z WARN [scheduler-1] Retry queue approaching threshold (85%) 
2026-12-28T08:04:41.250Z ERROR [http-nio-8080-exec-5] Upstream timeout calling billing-service; auth=[REDACTED_JWT]\_wW1gFWFOEjXk java.net.SocketTimeoutException: Read timed out at java.base/sun.nio.ch.NioSocketImpl.timedRead(NioSocketImpl.java:278) 
```

- `Error time gaps` lists durations between consecutive `ERROR` entries that have valid timestamps, separated by commas, or `none` if there are no gaps.
- Durations of one minute or more are formatted as `Xm Y.YYs`; shorter durations are formatted as `Y.YYs`.
- When no lines match the filter, the lines section shows `(none)`.

## Design & Error-Handling Notes

- **Decoupled masker:** `SensitiveDataMasker` is a standalone class with no CLI, file-I/O, or report dependencies. It exposes a single `mask(String)` method and can be reused in other projects or pipelines.
- **Safe streaming:** `LogScrubberService` opens input with `Files.lines(path)` inside a `try-with-resources` block, ensuring the underlying stream is closed even if parsing or processing fails.
- **Predictable exit codes:** The CLI exits with `0` on success or help and `1` on invalid arguments or I/O errors, printing error details to `stderr`.
- **Malformed input tolerance:** Parser failures are non-fatal—unparseable timestamps become `Optional.empty()`, unknown or indented/stack-trace lines are classified as `UNKNOWN`, and scanning continues line by line.

## Examples

```bash
# Show help
java -jar target/log-scrubber.jar --help

# Scan a log file using the default level (WARN) and print the report to stdout
java -jar target/log-scrubber.jar fixtures/sample.log

# Include all log levels and write the sanitized report to a file
java -jar target/log-scrubber.jar fixtures/sample.log --level=ALL --out=target/reports/clean-report.txt

# Emit only ERROR entries to stdout
java -jar target/log-scrubber.jar --level=ERROR fixtures/sample.log
```

## Sample Fixture

`fixtures/sample.log` contains sample entries exercising `INFO`, `WARN`, and `ERROR` parsing, email/JWT/credit-card masking, and error timestamp gap calculation. It also includes deliberately malformed/embedded content (for example, a line without a leading timestamp and multiple entries concatenated on a single line) to demonstrate the parser's `UNKNOWN`/fallback classification behavior.
