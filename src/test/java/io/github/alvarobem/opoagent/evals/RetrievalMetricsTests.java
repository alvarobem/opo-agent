package io.github.alvarobem.opoagent.evals;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RetrievalMetricsTests {

    private static final ArticleKey ART_21 = new ArticleKey("Ley 39/2015", "21");
    private static final ArticleKey ART_30 = new ArticleKey("Ley 39/2015", "30");
    private static final ArticleKey CE_30 = new ArticleKey("Constitución Española", "30");

    private static EvalCase caseOf(String id, String type, ArticleKey... expected) {
        return new EvalCase(id, "question " + id, List.of(expected), type);
    }

    @Test
    void isAHitWhenAnExpectedArticleIsAmongTheFirstK() {
        assertThat(RetrievalMetrics.isHit(caseOf("a", "concept", ART_21), List.of(ART_30, ART_21), 5)).isTrue();
    }

    @Test
    void isAMissWhenTheExpectedArticleIsBeyondK() {
        List<ArticleKey> retrieved = List.of(ART_30, CE_30, ART_21);

        assertThat(RetrievalMetrics.isHit(caseOf("a", "concept", ART_21), retrieved, 2)).isFalse();
    }

    @Test
    void anyOfTheAcceptableArticlesIsEnough() {
        assertThat(RetrievalMetrics.isHit(caseOf("a", "concept", ART_21, ART_30), List.of(ART_30), 5)).isTrue();
    }

    @Test
    void theArticleNumberAloneDoesNotMatch() {
        // "Artículo 30" exists in all three norms: only the pair (norm, article) identifies an article.
        assertThat(RetrievalMetrics.isHit(caseOf("a", "concept", ART_30), List.of(CE_30), 5)).isFalse();
    }

    @Test
    void anEmptyResultIsAMiss() {
        assertThat(RetrievalMetrics.isHit(caseOf("a", "concept", ART_21), List.of(), 5)).isFalse();
    }

    @Test
    void hitRateIsComputedPerSegment() {
        List<EvalCase> cases = List.of(
                caseOf("a", "concept", ART_21), caseOf("b", "concept", ART_21), caseOf("c", "deadline", ART_30));
        Map<String, Boolean> hits = Map.of("a", true, "b", false, "c", true);

        assertThat(RetrievalMetrics.hitRateBy(cases, hits, EvalCase::type))
                .containsOnly(Map.entry("concept", 0.5), Map.entry("deadline", 1.0));
    }
}
