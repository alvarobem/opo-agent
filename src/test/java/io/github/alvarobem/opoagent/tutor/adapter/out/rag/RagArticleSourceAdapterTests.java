package io.github.alvarobem.opoagent.tutor.adapter.out.rag;

import io.github.alvarobem.opoagent.rag.application.port.in.LookupArticleUseCase;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RagArticleSourceAdapterTests {

    private static final LocalDate D2015 = LocalDate.of(2015, 10, 2);

    private static Hit hit(String article, int position, String text, double rank) {
        return new Hit("Ley 39/2015", article, D2015, "BOE-A-2015-10565", text, position, rank);
    }

    private static final LookupArticleUseCase NO_REFERENCE = query -> new LookupArticleResult.NoReference();

    private static Article article(String number, String text) {
        return new Article(new ArticleRef("Ley 39/2015", number), D2015, "BOE-A-2015-10565", text);
    }

    @Test
    void searchesTheQuestionWithTheConfiguredLimit() {
        var asked = new ArrayList<Object>();
        var adapter = new RagArticleSourceAdapter(NO_REFERENCE, query -> {
            asked.add(query.text());
            asked.add(query.topK());
            return new SearchFragmentsResult(List.of(hit("30", 0, "1. plazos", 0.56)));
        }, 5);

        var articles = adapter.findRelevant("¿plazos?");

        assertThat(asked).containsExactly("¿plazos?", 5);
        assertThat(articles).containsExactly(article("30", "1. plazos"));
    }

    @Test
    void theFragmentsOfOneArticleBecomeOneArticle() {
        var articles = RagArticleSourceAdapter.assemble(List.of(hit("30", 0, "1. plazos", 0.5)));

        assertThat(articles).containsExactly(article("30", "1. plazos"));
    }

    @Test
    void consecutiveFragmentsAreJoinedWithoutAMarkAndInPositionOrderNotRelevanceOrder() {
        var articles = RagArticleSourceAdapter.assemble(List.of(
                hit("30", 1, "2. meses", 0.6),
                hit("30", 0, "1. días", 0.3)));

        assertThat(articles).containsExactly(article("30", "1. días\n2. meses"));
    }

    @Test
    void aMissingFragmentBetweenTwoIsMarkedAsOmittedText() {
        var articles = RagArticleSourceAdapter.assemble(List.of(
                hit("30", 2, "3. meses", 0.6),
                hit("30", 0, "1. días", 0.3)));

        assertThat(articles).containsExactly(article("30", "1. días\n[…]\n3. meses"));
    }

    @Test
    void articlesKeepTheOrderOfTheirBestFragment() {
        var articles = RagArticleSourceAdapter.assemble(List.of(
                hit("80", 0, "Informes", 0.6),
                hit("30", 0, "Plazos", 0.5),
                hit("80", 1, "Plazo de informe", 0.4)));

        assertThat(articles).containsExactly(article("80", "Informes\nPlazo de informe"), article("30", "Plazos"));
    }

    @Test
    void nothingFoundIsAnEmptyList() {
        var adapter = new RagArticleSourceAdapter(NO_REFERENCE, query -> new SearchFragmentsResult(List.of()), 5);

        assertThat(adapter.findRelevant("¿vacaciones?")).isEmpty();
    }

    @Test
    void aQuestionThatNamesAnArticleIsAnsweredFromThatArticleAndTheSearchIsNotUsed() {
        var searched = new ArrayList<String>();
        var adapter = new RagArticleSourceAdapter(
                query -> new LookupArticleResult.Found(List.of(
                        hit("122", 1, "2. Segundo.", 0), hit("122", 0, "Artículo 122.", 0))),
                query -> {
                    searched.add(query.text());
                    return new SearchFragmentsResult(List.of());
                }, 5);

        var articles = adapter.findRelevant("art. 122 de la 39/2015");

        assertThat(articles).containsExactly(article("122", "Artículo 122.\n2. Segundo."));
        assertThat(searched).isEmpty();
    }

    @Test
    void anArticleTheCorpusDoesNotHaveIsNotSearchedForAnotherOne() {
        var searched = new ArrayList<String>();
        var adapter = new RagArticleSourceAdapter(
                query -> new LookupArticleResult.NotFound(),
                query -> {
                    searched.add(query.text());
                    return new SearchFragmentsResult(List.of(hit("30", 0, "otro artículo", 0.5)));
                }, 5);

        assertThat(adapter.findRelevant("art. 9999 de la 39/2015")).isEmpty();
        assertThat(searched).isEmpty();
    }
}
