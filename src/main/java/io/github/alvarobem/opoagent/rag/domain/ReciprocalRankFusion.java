package io.github.alvarobem.opoagent.rag.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Reciprocal Rank Fusion: merges the full-text and the vector ranking of fragments into one, using only the position
 * of each fragment in each ranking (never its score, which is not comparable between searches).
 * {@code score(f) = sum over the two rankings of 1 / (k + position)}, positions starting at 1.
 */
public record ReciprocalRankFusion(int k) {

    public ReciprocalRankFusion {
        if (k <= 0) {
            throw new IllegalArgumentException("k must be positive");
        }
    }

    /**
     * Fuses both rankings, each one best first. The result is best first and each fragment carries its fused score
     * as {@code rank}. A fragment missing from one ranking just adds nothing for it. Equal scores keep the order in
     * which the fragments first appeared (full text first, then vector).
     */
    public List<RetrievedFragment> fuse(List<RetrievedFragment> fullText, List<RetrievedFragment> vector) {
        var scored = new ArrayList<Scored>();
        accumulate(fullText, scored);
        accumulate(vector, scored);
        // The stream sort is stable, so equal scores keep the order of first appearance.
        return scored.stream()
                .sorted(Comparator.comparingDouble((Scored s) -> s.score).reversed())
                .map(s -> s.fragment.withRank(s.score))
                .toList();
    }

    private void accumulate(List<RetrievedFragment> ranking, List<Scored> scored) {
        for (int index = 0; index < ranking.size(); index++) {
            var fragment = ranking.get(index);
            double contribution = 1.0 / (k + index + 1);
            scored.stream()
                    .filter(s -> s.fragment.sameFragmentAs(fragment))
                    .findFirst()
                    .ifPresentOrElse(s -> s.score += contribution, () -> scored.add(new Scored(fragment, contribution)));
        }
    }

    private static final class Scored {
        private final RetrievedFragment fragment;
        private double score;

        private Scored(RetrievedFragment fragment, double score) {
            this.fragment = fragment;
            this.score = score;
        }
    }
}
