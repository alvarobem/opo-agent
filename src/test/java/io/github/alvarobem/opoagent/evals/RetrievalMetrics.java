package io.github.alvarobem.opoagent.evals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The retrieval metric: hit rate. Written by the developer (P1-09). */
final class RetrievalMetrics {

    private RetrievalMetrics() {
    }

    /**
     * Whether the case is a hit: at least one of the first {@code k} retrieved articles is one the case expects.
     * {@code retrieved} holds one key per retrieved fragment, best first, so an article may appear more than once.
     */
    static boolean isHit(EvalCase evalCase, List<ArticleKey> retrieved, int k) {
        List<ArticleKey> topk = retrieved.subList(0, Math.min(k, retrieved.size()));
        return topk.stream().anyMatch(evalCase.expected()::contains);
    }

    private static boolean wasHit(Map<String, Boolean> hits, EvalCase evalCase) {
        Boolean hit = hits.get(evalCase.id());
        if (hit == null) {
            throw new IllegalArgumentException("No result for case " + evalCase.id());
        }
        return hit;
    }

    /**
     * Hit rate (hits / cases, between 0 and 1) of the cases grouped by {@code segment}. {@code hits} says, for each
     * case id, whether it was a hit. Segments with no cases do not appear.
     */
    static Map<String, Double> hitRateBy(List<EvalCase> cases, Map<String, Boolean> hits,
                                         Function<EvalCase, String> segment) {
        return cases.stream().collect(Collectors.groupingBy(segment, LinkedHashMap::new,
                Collectors.averagingInt(evalCase -> wasHit(hits, evalCase) ? 1 : 0)));
    }
}
