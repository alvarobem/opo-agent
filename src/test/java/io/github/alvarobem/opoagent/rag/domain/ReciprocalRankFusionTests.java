package io.github.alvarobem.opoagent.rag.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReciprocalRankFusionTests {

    private static final LocalDate VERSION = LocalDate.of(2015, 10, 2);

    private static RetrievedFragment fragment(String article, int position, double rank) {
        return new RetrievedFragment("Ley 39/2015", article, VERSION, "BOE-A-2015-10565", "texto", position, rank);
    }

    @Test
    void aFragmentInBothRankingsBeatsOnesInOnlyOne() {
        var fulltext = List.of(fragment("122", 0, 9.0), fragment("112", 0, 5.0));
        var vector = List.of(fragment("121", 0, 0.9), fragment("122", 0, 0.8));

        var fused = new ReciprocalRankFusion(60).fuse(fulltext, vector);

        assertThat(fused).extracting(RetrievedFragment::article).containsExactly("122", "121", "112");
    }

    @Test
    void theScoreIsTheSumOfOneOverKPlusPosition() {
        var fulltext = List.of(fragment("122", 0, 9.0));
        var vector = List.of(fragment("121", 0, 0.9), fragment("122", 0, 0.8));

        var fused = new ReciprocalRankFusion(60).fuse(fulltext, vector);

        assertThat(fused.get(0).rank()).isCloseTo(1.0 / 61 + 1.0 / 62, org.assertj.core.data.Offset.offset(1e-12));
        assertThat(fused.get(1).rank()).isCloseTo(1.0 / 61, org.assertj.core.data.Offset.offset(1e-12));
    }

    @Test
    void theConstantKSoftensTheWeightOfTheTopPositions() {
        var only = List.of(fragment("122", 0, 1.0));

        assertThat(new ReciprocalRankFusion(1).fuse(only, List.of()).get(0).rank()).isEqualTo(0.5);
        assertThat(new ReciprocalRankFusion(9).fuse(only, List.of()).get(0).rank()).isEqualTo(0.1);
    }

    @Test
    void fragmentsOfTheSameArticleAtDifferentPositionsAreDifferentFragments() {
        var fulltext = List.of(fragment("21", 0, 9.0));
        var vector = List.of(fragment("21", 2, 0.9));

        var fused = new ReciprocalRankFusion(60).fuse(fulltext, vector);

        assertThat(fused).hasSize(2);
    }

    @Test
    void equalScoresKeepTheOrderOfFirstAppearance() {
        var fulltext = List.of(fragment("1", 0, 9.0));
        var vector = List.of(fragment("2", 0, 0.9));

        var fused = new ReciprocalRankFusion(60).fuse(fulltext, vector);

        assertThat(fused).extracting(RetrievedFragment::article).containsExactly("1", "2");
    }

    @Test
    void anEmptyRankingContributesNothing() {
        var vector = List.of(fragment("121", 0, 0.9));

        var fused = new ReciprocalRankFusion(60).fuse(List.of(), vector);

        assertThat(fused).extracting(RetrievedFragment::article).containsExactly("121");
    }

    @Test
    void noRankingsGiveNoResults() {
        assertThat(new ReciprocalRankFusion(60).fuse(List.of(), List.of())).isEmpty();
    }

    @Test
    void kMustBePositive() {
        assertThatThrownBy(() -> new ReciprocalRankFusion(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
