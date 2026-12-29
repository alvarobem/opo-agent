package io.github.alvarobem.opoagent.evals;

import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RagRetrieverTests {

    private static Hit hit(String norm, String article) {
        return new Hit(norm, article, LocalDate.of(2016, 10, 2), "BOE-A-X", "text", 0, 1.0);
    }

    private static final SearchFragmentsResult SEARCHED = new SearchFragmentsResult(
            List.of(hit("Ley 39/2015", "21"), hit("Ley 39/2015", "21"), hit("Ley 40/2015", "3")));

    @Test
    void aQuestionWithoutAReferenceGoesToSearch() {
        var retriever = new RagRetriever(query -> new LookupArticleResult.NoReference(), query -> SEARCHED, 5);

        assertThat(retriever.retrieve("¿plazo?")).containsExactly(
                new ArticleKey("Ley 39/2015", "21"), new ArticleKey("Ley 39/2015", "21"),
                new ArticleKey("Ley 40/2015", "3"));
    }

    @Test
    void aFoundReferenceIsAnsweredByLookupAndSearchIsNeverCalled() {
        var found = new LookupArticleResult.Found(List.of(hit("Constitución Española", "14")));
        var retriever = new RagRetriever(query -> found, query -> { throw new AssertionError("must not search"); }, 5);

        assertThat(retriever.retrieve("art. 14 CE")).containsExactly(new ArticleKey("Constitución Española", "14"));
    }

    @Test
    void aReferenceTheCorpusLacksRetrievesNothingAndDoesNotSearch() {
        var retriever = new RagRetriever(query -> new LookupArticleResult.NotFound(),
                query -> { throw new AssertionError("must not search"); }, 5);

        assertThat(retriever.retrieve("art. 999 de la Ley 39/2015")).isEmpty();
    }
}
