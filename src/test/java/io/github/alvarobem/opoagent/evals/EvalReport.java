package io.github.alvarobem.opoagent.evals;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The outcome of running every case: hit rate in aggregate and per segment, and the misses. */
record EvalReport(int k, List<Outcome> outcomes) {

    /** What one case retrieved and whether that counts as a hit. */
    record Outcome(EvalCase evalCase, boolean hit, List<ArticleKey> retrieved) {
    }

    EvalReport {
        outcomes = List.copyOf(outcomes);
    }

    double overall() {
        return outcomes.isEmpty() ? 0 : (double) hitCount(outcomes) / outcomes.size();
    }

    Map<String, Double> byNorm() {
        return rates(EvalCase::norm);
    }

    Map<String, Double> byType() {
        return rates(EvalCase::type);
    }

    List<Outcome> misses() {
        return outcomes.stream().filter(outcome -> !outcome.hit()).toList();
    }

    private Map<String, Double> rates(Function<EvalCase, String> segment) {
        List<EvalCase> cases = outcomes.stream().map(Outcome::evalCase).toList();
        Map<String, Boolean> hits = outcomes.stream()
                .collect(Collectors.toMap(outcome -> outcome.evalCase().id(), Outcome::hit));
        return RetrievalMetrics.hitRateBy(cases, hits, segment);
    }

    String toText() {
        var text = new StringBuilder();
        text.append("Retrieval hit rate @").append(k).append(", ").append(outcomes.size()).append(" cases\n");
        text.append(line("overall", outcomes)).append('\n');
        text.append("by norm\n");
        section(text, EvalCase::norm);
        text.append("by type\n");
        section(text, EvalCase::type);
        text.append("misses (").append(misses().size()).append(")\n");
        for (Outcome miss : misses()) {
            text.append("  ").append(miss.evalCase().id()).append("  ").append(miss.evalCase().question())
                    .append("\n      expected: ").append(labels(miss.evalCase().expected()))
                    .append("\n      got:      ").append(miss.retrieved().isEmpty() ? "(nothing)" : labels(miss.retrieved()))
                    .append('\n');
        }
        return text.toString();
    }

    private void section(StringBuilder text, Function<EvalCase, String> segment) {
        Map<String, List<Outcome>> groups = outcomes.stream()
                .collect(Collectors.groupingBy(outcome -> segment.apply(outcome.evalCase()), LinkedHashMap::new,
                        Collectors.toList()));
        groups.forEach((name, group) -> text.append("  ").append(line(name, group)).append('\n'));
    }

    private static String line(String name, List<Outcome> group) {
        int hits = hitCount(group);
        return String.format("%-24s %3d%%  (%d/%d)", name, Math.round(100.0 * hits / group.size()), hits, group.size());
    }

    private static int hitCount(List<Outcome> group) {
        return (int) group.stream().filter(Outcome::hit).count();
    }

    private static String labels(List<ArticleKey> keys) {
        return keys.stream().map(ArticleKey::label).collect(Collectors.joining(", "));
    }
}
