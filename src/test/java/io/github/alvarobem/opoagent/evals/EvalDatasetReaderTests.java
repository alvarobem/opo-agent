package io.github.alvarobem.opoagent.evals;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EvalDatasetReaderTests {

    static final Path DATASET = Path.of("src/test/resources/evals/retrieval-dataset.csv");

    @Test
    void readsTheRealDataset() {
        List<EvalCase> cases = EvalDatasetReader.read(DATASET);

        assertThat(cases).hasSize(25);
        assertThat(cases).extracting(EvalCase::id).doesNotHaveDuplicates();
        assertThat(cases).extracting(EvalCase::type).containsOnly("deadline", "concept", "direct-reference");
        assertThat(cases).extracting(EvalCase::norm)
                .containsOnly("Ley 39/2015", "Ley 40/2015", "Constitución Española");
    }

    @Test
    void aCaseKeepsEveryAcceptableArticle() {
        EvalCase q10 = EvalDatasetReader.read(DATASET).stream().filter(c -> c.id().equals("q10")).findFirst().orElseThrow();

        assertThat(q10.expected()).containsExactly(
                new ArticleKey("Ley 40/2015", "34"), new ArticleKey("Ley 40/2015", "32"));
    }
}
