package io.github.alvarobem.opoagent.tutor.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ArticleAssemblyTests {

    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);

    private static ArticleSource source(String article) {
        return new ArticleSource(new ArticleRef("Ley 39/2015", article), D2015, "BOE-A-2015-10565");
    }

    private static ArticleFragment fragment(String article, int position, String text) {
        return new ArticleFragment(source(article), position, text);
    }

    private static Article article(String number, String text) {
        return new Article(source(number), text);
    }

    @Test
    void theFragmentsOfOneArticleBecomeOneArticle() {
        var articles = Article.assemble(List.of(fragment("30", 0, "1. plazos")));

        assertThat(articles).containsExactly(article("30", "1. plazos"));
    }

    @Test
    void consecutiveFragmentsAreJoinedWithoutAMarkAndInPositionOrderNotRelevanceOrder() {
        var articles = Article.assemble(List.of(
                fragment("30", 1, "2. meses"),
                fragment("30", 0, "1. días")));

        assertThat(articles).containsExactly(article("30", "1. días\n2. meses"));
    }

    @Test
    void aMissingFragmentBetweenTwoIsMarkedAsOmittedText() {
        var articles = Article.assemble(List.of(
                fragment("30", 2, "3. meses"),
                fragment("30", 0, "1. días")));

        assertThat(articles).containsExactly(article("30", "1. días\n[…]\n3. meses"));
    }

    @Test
    void articlesKeepTheOrderOfTheirBestFragment() {
        var articles = Article.assemble(List.of(
                fragment("80", 0, "Informes"),
                fragment("30", 0, "Plazos"),
                fragment("80", 1, "Plazo de informe")));

        assertThat(articles).containsExactly(article("80", "Informes\nPlazo de informe"), article("30", "Plazos"));
    }

    @Test
    void theSameFragmentReturnedByTwoSearchesCountsOnce() {
        var articles = Article.assemble(List.of(
                fragment("30", 0, "1. plazos"),
                fragment("30", 0, "1. plazos")));

        assertThat(articles).containsExactly(article("30", "1. plazos"));
    }

    @Test
    void nothingReturnedIsAnEmptyList() {
        assertThat(Article.assemble(List.of())).isEmpty();
    }

    @Test
    void twoVersionsOfTheSameArticleAreTwoArticlesNeverOneMergedText() {
        var v2023 = new ArticleSource(new ArticleRef("Ley 39/2015", "30"), LocalDate.of(2023, 1, 1), "BOE-A-2023-1");

        var articles = Article.assemble(List.of(
                fragment("30", 0, "old text"),
                new ArticleFragment(v2023, 0, "new text")));

        assertThat(articles).containsExactly(article("30", "old text"), new Article(v2023, "new text"));
    }
}
