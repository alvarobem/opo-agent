package io.github.alvarobem.opoagent.tutor.adapter.in.tool;

import io.github.alvarobem.opoagent.rag.application.port.in.CorpusUnavailableException;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.tutor.application.research.ConsultedFragments;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ArticleSource;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ArticleToolsTests {

    private static final Hit HIT = new Hit("Constitución Española", "161", LocalDate.of(2011, 9, 27), "BOE-A-1978-31229",
            "El Tribunal Constitucional tiene jurisdicción…", 0, 0.5);

    private static final Article HIT_AS_ARTICLE = new Article(new ArticleSource(
            new ArticleRef("Constitución Española", "161"), LocalDate.of(2011, 9, 27), "BOE-A-1978-31229"),
            "El Tribunal Constitucional tiene jurisdicción…");

    private final ConsultedFragments consulted = new ConsultedFragments();
    private final ToolContext context = new ToolContext(consulted.toContext());

    private static ArticleTools tools(SearchFragmentsResult found, LookupArticleResult lookedUp) {
        return new ArticleTools(query -> found, query -> lookedUp, 5);
    }

    private static ArticleTools failing(RuntimeException failure) {
        return new ArticleTools(query -> {
            throw failure;
        }, query -> {
            throw failure;
        }, 5);
    }

    @Test
    void searchReturnsOnlyWhatTheModelNeedsAndRecordsWhatItWasGiven() {
        var tools = tools(new SearchFragmentsResult(List.of(HIT)), new LookupArticleResult.NotFound());

        var response = tools.searchArticle("recurso de inconstitucionalidad", context);

        assertThat(response).isEqualTo(new ToolResponse.Results("recurso de inconstitucionalidad", List.of(
                new ToolResponse.Fragment("Constitución Española", "161", "2011-09-27",
                        "El Tribunal Constitucional tiene jurisdicción…"))));
        assertThat(consulted.articles()).containsExactly(HIT_AS_ARTICLE);
    }

    @Test
    void nothingFoundIsAValidEmptyResultNotAnError() {
        var tools = tools(new SearchFragmentsResult(List.of()), new LookupArticleResult.NotFound());

        assertThat(tools.searchArticle("tema que no está", context))
                .isEqualTo(new ToolResponse.Results("tema que no está", List.of()));
        assertThat(tools.getArticle("Constitución Española", "999", context))
                .isEqualTo(new ToolResponse.Results("art. 999 de Constitución Española", List.of()));
        assertThat(consulted.articles()).isEmpty();
    }

    @Test
    void getArticleReturnsTheFragmentsOfTheArticle() {
        var tools = tools(new SearchFragmentsResult(List.of()), new LookupArticleResult.Found(List.of(HIT)));

        var response = tools.getArticle("Constitución Española", "161", context);

        assertThat(response).isInstanceOf(ToolResponse.Results.class);
        assertThat(consulted.articles()).containsExactly(HIT_AS_ARTICLE);
    }

    @Test
    void aBlankQueryOrAnUnreadableReferenceIsMalformedInput() {
        var tools = tools(new SearchFragmentsResult(List.of()), new LookupArticleResult.NoReference());

        assertThat(tools.searchArticle("  ", context)).isInstanceOfSatisfying(ToolError.class,
                error -> assertThat(error.errorCategory()).isEqualTo(ErrorCategory.MALFORMED_INPUT));
        assertThat(tools.getArticle("???", "x", context)).isInstanceOfSatisfying(ToolError.class,
                error -> assertThat(error.errorCategory()).isEqualTo(ErrorCategory.MALFORMED_INPUT));
    }

    @Test
    void aFailedAccessIsAStructuredErrorNeverAnEmptyResult() {
        var unavailable = failing(new CorpusUnavailableException("connection to 10.0.0.5 refused", new RuntimeException()));
        var bug = failing(new IllegalStateException("select * from fragments where secret"));

        assertThat(unavailable.searchArticle("plazo", context)).isInstanceOfSatisfying(ToolError.class, error -> {
            assertThat(error.errorCategory()).isEqualTo(ErrorCategory.UNAVAILABLE);
            assertThat(error.isRetryable()).isTrue();
            assertThat(error.message()).isEqualTo("The article store did not answer.");
        });
        assertThat(bug.searchArticle("plazo", context)).isInstanceOfSatisfying(ToolError.class, error -> {
            assertThat(error.errorCategory()).isEqualTo(ErrorCategory.INTERNAL_ERROR);
            assertThat(error.message()).doesNotContain("select").doesNotContain("secret");
        });
    }

    @Test
    void eachDescriptionStatesWhenToUseTheOtherTool() throws NoSuchMethodException {
        String search = describe("searchArticle", String.class, ToolContext.class);
        String get = describe("getArticle", String.class, String.class, ToolContext.class);

        assertThat(search).contains("get_article").doesNotContain("TODO");
        assertThat(get).contains("search_article").doesNotContain("TODO");
    }

    private static String describe(String method, Class<?>... types) throws NoSuchMethodException {
        Method m = ArticleTools.class.getMethod(method, types);
        return m.getAnnotation(Tool.class).description();
    }
}
