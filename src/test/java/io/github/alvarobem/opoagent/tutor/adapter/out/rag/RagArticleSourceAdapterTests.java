package io.github.alvarobem.opoagent.tutor.adapter.out.rag;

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

    @Test
    void searchesTheQuestionWithTheConfiguredLimitAndTurnsEachFragmentIntoAnArticle() {
        var asked = new ArrayList<Object>();
        var adapter = new RagArticleSourceAdapter(query -> {
            asked.add(query.text());
            asked.add(query.topK());
            return new SearchFragmentsResult(List.of(
                    new Hit("Ley 39/2015", "30", D2015, "BOE-A-2015-10565", "Artículo 30\n1. plazos", 0.56),
                    new Hit("Ley 39/2015", "30", D2015, "BOE-A-2015-10565", "2. meses", 0.2)));
        }, 5);

        var articles = adapter.findRelevant("¿plazos?");

        assertThat(asked).containsExactly("¿plazos?", 5);
        assertThat(articles).containsExactly(
                new Article(new ArticleRef("Ley 39/2015", "30"), D2015, "BOE-A-2015-10565", "Artículo 30\n1. plazos"),
                new Article(new ArticleRef("Ley 39/2015", "30"), D2015, "BOE-A-2015-10565", "2. meses"));
    }

    @Test
    void nothingFoundIsAnEmptyList() {
        var adapter = new RagArticleSourceAdapter(query -> new SearchFragmentsResult(List.of()), 5);

        assertThat(adapter.findRelevant("¿vacaciones?")).isEmpty();
    }
}
