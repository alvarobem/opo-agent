package io.github.alvarobem.opoagent.evals;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

/** Reads the dataset: a header line, then {@code id;question;expected;type} with alternatives joined by {@code |}. */
final class EvalDatasetReader {

    private EvalDatasetReader() {
    }

    static List<EvalCase> read(Path file) {
        try {
            return Files.readAllLines(file, StandardCharsets.UTF_8).stream()
                    .skip(1)
                    .filter(line -> !line.isBlank())
                    .map(EvalDatasetReader::parseLine)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
    }

    private static EvalCase parseLine(String line) {
        String[] fields = line.split(";", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Expected 4 fields but found " + fields.length + ": " + line);
        }
        List<ArticleKey> expected = Arrays.stream(fields[2].split("\\|")).map(ArticleKey::parse).toList();
        return new EvalCase(fields[0].strip(), fields[1].strip(), expected, fields[3].strip());
    }
}
