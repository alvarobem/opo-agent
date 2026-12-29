package io.github.alvarobem.opoagent.rag.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class RetrievedFragmentTests {

    private static RetrievedFragment fragment(String norm, String article, LocalDate version, int position,
                                              String text, double rank) {
        return new RetrievedFragment(norm, article, version, "BOE-A-2015-10565", text, position, rank);
    }

    private static final LocalDate V1 = LocalDate.of(2015, 10, 2);

    @Test
    void theSamePieceFoundByTwoSearchesIsTheSameFragmentWhateverItsRankOrText() {
        var a = fragment("Ley 39/2015", "21", V1, 0, "texto a", 9.0);
        var b = fragment("Ley 39/2015", "21", V1, 0, "texto b", 0.3);

        assertThat(a.sameFragmentAs(b)).isTrue();
    }

    @Test
    void anotherPositionNormArticleOrVersionIsAnotherFragment() {
        var base = fragment("Ley 39/2015", "21", V1, 0, "t", 1.0);

        assertThat(base.sameFragmentAs(fragment("Ley 39/2015", "21", V1, 1, "t", 1.0))).isFalse();
        assertThat(base.sameFragmentAs(fragment("Ley 39/2015", "22", V1, 0, "t", 1.0))).isFalse();
        assertThat(base.sameFragmentAs(fragment("Constitución", "21", V1, 0, "t", 1.0))).isFalse();
        assertThat(base.sameFragmentAs(fragment("Ley 39/2015", "21", LocalDate.of(2020, 1, 1), 0, "t", 1.0)))
                .isFalse();
    }
}
