package dev.logscrubber;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.stream.Stream;

public class LogScrubberService {

    public void inspectFile(String inputFilePath) throws IOException {
        // 1. Validate path
        Path path = Path.of(inputFilePath);

        if (!Files.exists(path) || !Files.isRegularFile(path)) {
            throw new NoSuchFileException(inputFilePath);
        }

        if (!Files.isReadable(path)) {
            throw new IOException("File is not readable: " + path);
        }

        // 2. Stream lazily and close the underlying file handle automatically
        try (Stream<String> lines = Files.lines(path)) {
            lines.forEach(System.out::println);
        }
    }
}

