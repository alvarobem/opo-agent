package io.github.alvarobem.opoagent.evals;

import java.util.List;

/**
 * One labelled question. {@code expected} lists every article that answers it: retrieving any one is a hit. The first
 * one names the case's norm segment; {@code type} is its question-type segment.
 */
record EvalCase(String id, String question, List<ArticleKey> expected, String type) {

    EvalCase {
        if (expected.isEmpty()) {
            throw new IllegalArgumentException("Case " + id + " has no expected article");
        }
        expected = List.copyOf(expected);
    }

    String norm() {
        return expected.getFirst().norm();
    }
}
