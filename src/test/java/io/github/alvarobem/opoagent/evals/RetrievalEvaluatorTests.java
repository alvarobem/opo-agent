package io.github.alvarobem.opoagent.evals;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RetrievalEvaluatorTests {

    private static final ArticleKey ART_21 = new ArticleKey("Ley 39/2015", "21");
    private static final ArticleKey ART_30 = new ArticleKey("Ley 39/2015", "30");
    private static final ArticleKey CE_14 = new ArticleKey("Constitución Española", "14");

    private static final List<EvalCase> CASES = List.of(
            new EvalCase("a", "plazo", List.of(ART_21), "deadline"),
            new EvalCase("b", "cómputo", List.of(ART_30), "deadline"),
            new EvalCase("c", "igualdad", List.of(CE_14), "concept"));

    // a hits, b misses (gets art. 21), c is found beyond k=1
    private static final Map<String, List<ArticleKey>> RESULTS = Map.of(
            "plazo", List.of(ART_21),
            "cómputo", List.of(ART_21),
            "igualdad", List.of(ART_21, CE_14));

    @Test
    void scoresEveryCaseAndGroupsBySegment() {
        EvalReport report = RetrievalEvaluator.evaluate(CASES, RESULTS::get, 1);

        assertThat(report.overall()).isEqualTo(1.0 / 3);
        assertThat(report.byType()).containsOnly(Map.entry("deadline", 0.5), Map.entry("concept", 0.0));
        assertThat(report.byNorm()).containsOnly(
                Map.entry("Ley 39/2015", 0.5), Map.entry("Constitución Española", 0.0));
        assertThat(report.misses()).extracting(o -> o.evalCase().id()).containsExactly("b", "c");
    }

    @Test
    void theReportListsEachMissWithWhatWasExpectedAndWhatCameBack() {
        String text = RetrievalEvaluator.evaluate(CASES, RESULTS::get, 1).toText();

        assertThat(text).contains("@1, 3 cases", "overall", "33%  (1/3)", "deadline", "50%  (1/2)",
                "misses (2)", "b  cómputo", "expected: Ley 39/2015#30", "got:      Ley 39/2015#21");
    }
}
