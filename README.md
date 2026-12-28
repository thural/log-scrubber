# log-scrubber

A lightweight Java CLI utility for inspecting, filtering, and sanitizing application log files with zero external dependencies. Built using pure Java SE 21 (`java.nio.file`, `java.time`, `Optional`, `Stream`, and pre-compiled regex patterns).

### Key Features

* **Lazy File Streaming:** Reads large log files line-by-line via `Files.lines` without loading the entire file into memory.
* **Severity Filtering:** Filters log entries by minimum threshold (`ERROR`, `WARN`, or `ALL`).
* **Error Gap Analysis:** Safely parses ISO-8601 timestamps with `Optional<Instant>` and calculates elapsed time between consecutive `ERROR` events.
* **PII Redaction:** Masks email addresses, JWT tokens, and 16-digit credit card numbers with `[REDACTED_*]` placeholders.
* **Flexible Output:** Prints formatted summary reports to `stdout` or writes them to a target file via `--out=<path>`.

## Build & Package

Compile the source files and package an executable JAR:

```bash
javac -d target/classes src/main/java/dev/logscrubber/*.java
jar --create --file target/log-scrubber.jar --main-class dev.logscrubber.Main -C target/classes .
```

## Usage

```bash
java -jar target/log-scrubber.jar [OPTIONS] <input-file>
```

### Options

* `--level=<ERROR|WARN|ALL>` — Minimum log severity to include in output (default: `WARN`)
* `--out=<path>` — Write the formatted report to a file instead of `stdout` (creates parent directories automatically)
* `-h, --help` — Display usage instructions

### Examples

```bash
# Show help
java -jar target/log-scrubber.jar --help

# Scan a log file using default level (WARN) and print report to stdout
java -jar target/log-scrubber.jar fixtures/sample.log

# Include all log levels and write the sanitized report to a file
java -jar target/log-scrubber.jar fixtures/sample.log --level=ALL --out=target/reports/clean-report.txt
```
