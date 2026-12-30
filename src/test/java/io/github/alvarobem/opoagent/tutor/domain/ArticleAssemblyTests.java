package io.github.alvarobem.opoagent.tutor.adapter.out.rag;

import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class FragmentsAssemblerTests {

    private final FragmentsAssembler assembler = new FragmentsAssembler();

    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);

    private static Hit hit(String article, int position, String text, double rank) {
        return new Hit("Ley 39/2015", article, D2015, "BOE-A-2015-10565", text, position, rank);
    }

    private static Article article(String number, String text) {
        return new Article(new ArticleRef("Ley 39/2015", number), D2015, "BOE-A-2015-10565", text);
    }

    @Test
    void theFragmentsOfOneArticleBecomeOneArticle() {
        var articles = assembler.assemble(List.of(hit("30", 0, "1. plazos", 0.5)));

        assertThat(articles).containsExactly(article("30", "1. plazos"));
    }

    @Test
    void consecutiveFragmentsAreJoinedWithoutAMarkAndInPositionOrderNotRelevanceOrder() {
        var articles = assembler.assemble(List.of(
                hit("30", 1, "2. meses", 0.6),
                hit("30", 0, "1. días", 0.3)));

        assertThat(articles).containsExactly(article("30", "1. días\n2. meses"));
    }

    @Test
    void aMissingFragmentBetweenTwoIsMarkedAsOmittedText() {
        var articles = assembler.assemble(List.of(
                hit("30", 2, "3. meses", 0.6),
                hit("30", 0, "1. días", 0.3)));

        assertThat(articles).containsExactly(article("30", "1. días\n[…]\n3. meses"));
    }

    @Test
    void articlesKeepTheOrderOfTheirBestFragment() {
        var articles = assembler.assemble(List.of(
                hit("80", 0, "Informes", 0.6),
                hit("30", 0, "Plazos", 0.5),
                hit("80", 1, "Plazo de informe", 0.4)));

        assertThat(articles).containsExactly(article("80", "Informes\nPlazo de informe"), article("30", "Plazos"));
    }

    @Test
    void theSameFragmentReturnedByTwoSearchesCountsOnce() {
        var articles = assembler.assemble(List.of(
                hit("30", 0, "1. plazos", 0.5),
                hit("30", 0, "1. plazos", 0.4)));

        assertThat(articles).containsExactly(article("30", "1. plazos"));
    }

    @Test
    void nothingReturnedIsAnEmptyList() {
        assertThat(assembler.assemble(List.of())).isEmpty();
    }
}
