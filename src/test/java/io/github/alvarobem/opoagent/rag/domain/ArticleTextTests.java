package io.github.alvarobem.opoagent.rag.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ArticleTextTests {

    private static final String REF = "Ley 39/2015 · Artículo 122";

    /** A 51-character paragraph that starts like an apartado, so two joined by "\n" take 103 characters. */
    private static String apartado(int number) {
        return number + ". " + "a".repeat(48);
    }

    @Test
    void anArticleThatFitsStaysWhole() {
        var article = new ArticleText("Constitución · Artículo 14", "Artículo 14\nLos españoles son iguales ante la ley.");

        var fragments = article.split(1500);

        assertThat(fragments).containsExactly(new Fragment("Constitución · Artículo 14", 0,
                "Artículo 14\nLos españoles son iguales ante la ley."));
    }

    @Test
    void aLongArticleIsCutBetweenParagraphsGroupingAsManyAsFit() {
        var article = new ArticleText(REF, String.join("\n", apartado(1), apartado(2), apartado(3)));

        var fragments = article.split(110);

        assertThat(fragments).extracting(Fragment::text).containsExactly(
                apartado(1) + "\n" + apartado(2),
                apartado(3));
    }

    @Test
    void everyFragmentKeepsTheArticleReferenceAndItsOrder() {
        var article = new ArticleText(REF, String.join("\n", apartado(1), apartado(2), apartado(3)));

        var fragments = article.split(60);

        assertThat(fragments).extracting(Fragment::reference).containsOnly(REF);
        assertThat(fragments).extracting(Fragment::position).containsExactly(0, 1, 2);
    }

    @Test
    void noFragmentPassesTheLimitAndNoTextIsLost() {
        var paragraphs = List.of(apartado(1), apartado(2), apartado(3), apartado(4));
        var article = new ArticleText(REF, String.join("\n", paragraphs));

        var fragments = article.split(160);

        assertThat(fragments).allSatisfy(fragment -> assertThat(fragment.text().length()).isLessThanOrEqualTo(160));
        assertThat(String.join("\n", fragments.stream().map(Fragment::text).toList()))
                .isEqualTo(String.join("\n", paragraphs));
    }

    @Test
    void theSeparatorBetweenParagraphsCountsTowardsTheLimit() {
        var article = new ArticleText(REF, String.join("\n", apartado(1), apartado(2)));

        var fragments = article.split(102);

        assertThat(fragments).extracting(Fragment::text).containsExactly(apartado(1), apartado(2));
    }

    @Test
    void aParagraphLongerThanTheLimitStaysAloneAndNothingIsLost() {
        var longParagraph = "2. " + "b".repeat(200);
        var article = new ArticleText(REF, String.join("\n", apartado(1), longParagraph, apartado(3)));

        var fragments = article.split(100);

        assertThat(fragments).extracting(Fragment::text).containsExactly(apartado(1), longParagraph, apartado(3));
    }

    @Test
    void aParagraphLongerThanTheLimitAtTheStartStaysAlone() {
        var longParagraph = "b".repeat(200);
        var article = new ArticleText(REF, String.join("\n", longParagraph, apartado(2)));

        var fragments = article.split(100);

        assertThat(fragments).extracting(Fragment::text).containsExactly(longParagraph, apartado(2));
    }

    @Test
    void aParagraphThatFillsTheLimitExactlyFitsInItsFragment() {
        var exact = "c".repeat(100);
        var article = new ArticleText(REF, String.join("\n", exact, apartado(2)));

        var fragments = article.split(100);

        assertThat(fragments).extracting(Fragment::text).containsExactly(exact, apartado(2));
    }
}
