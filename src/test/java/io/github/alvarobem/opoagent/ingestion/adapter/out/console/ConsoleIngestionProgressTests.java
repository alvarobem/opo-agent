package io.github.alvarobem.opoagent.ingestion.adapter.out.console;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class ConsoleIngestionProgressTests {

    private final ByteArrayOutputStream captured = new ByteArrayOutputStream();
    private final ConsoleIngestionProgress console =
            new ConsoleIngestionProgress(new PrintStream(captured, true, StandardCharsets.UTF_8));

    private String lines() {
        return captured.toString(StandardCharsets.UTF_8);
    }

    @Test
    void showsTheTotalWhenANormStarts() {
        console.normStarted("N1", "Una norma", 4);

        assertThat(lines()).isEqualTo("N1 (Una norma): 4 blocks" + System.lineSeparator());
    }

    @Test
    void printsOneLineEveryTenPercentAndNothingInBetween() {
        for (int processed = 1; processed <= 100; processed++) {
            console.blockProcessed("N1", processed, 100);
        }

        assertThat(lines().lines()).hasSize(10).first().isEqualTo("  N1 10/100 (10%)");
        assertThat(lines().lines()).last().isEqualTo("  N1 100/100 (100%)");
    }

    @Test
    void aSmallNormStillReportsItsLastBlock() {
        console.blockProcessed("N1", 1, 3);
        console.blockProcessed("N1", 2, 3);
        console.blockProcessed("N1", 3, 3);

        assertThat(lines()).endsWith("  N1 3/3 (100%)" + System.lineSeparator());
    }
}
