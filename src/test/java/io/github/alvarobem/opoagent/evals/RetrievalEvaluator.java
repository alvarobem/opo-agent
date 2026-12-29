package io.github.alvarobem.opoagent.evals;

import java.util.List;
import java.util.function.Function;

/** Runs every case through a retrieval function and scores it with {@link RetrievalMetrics}. */
final class RetrievalEvaluator {

    private RetrievalEvaluator() {
    }

    static EvalReport evaluate(List<EvalCase> cases, Function<String, List<ArticleKey>> retrieve, int k) {
        List<EvalReport.Outcome> outcomes = cases.stream()
                .map(evalCase -> {
                    List<ArticleKey> retrieved = retrieve.apply(evalCase.question());
                    return new EvalReport.Outcome(evalCase, RetrievalMetrics.isHit(evalCase, retrieved, k), retrieved);
                })
                .toList();
        return new EvalReport(k, outcomes);
    }
}
