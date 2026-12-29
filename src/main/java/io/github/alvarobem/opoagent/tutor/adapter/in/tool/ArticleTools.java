package io.github.alvarobem.opoagent.tutor.adapter.in.tool;

import io.github.alvarobem.opoagent.rag.application.port.in.LookupArticleUseCase;
import io.github.alvarobem.opoagent.rag.application.port.in.SearchFragmentsUseCase;
import io.github.alvarobem.opoagent.rag.application.query.LookupArticleQuery;
import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The two tools of the chat (PRODUCT.md §7.1). Inbound adapters: they translate the model's call into a use case
 * call and the result into a {@link ToolResponse}; they decide nothing. Only what is in force today is looked up
 * (invariant 5), so there is no date argument.
 *
 * <p>Every fragment returned is also added to the list held in the {@link ToolContext} under {@link #CONSULTED}:
 * that is how the caller knows which articles the model was given and can check its citations against them.
 */
@Component
@RequiredArgsConstructor
public class ArticleTools {

    /** Key of the {@code List<Hit>} in the tool context that collects what the tools returned in one request. */
    public static final String CONSULTED = "consultedFragments";

    private final SearchFragmentsUseCase search;
    private final LookupArticleUseCase lookup;

    @Value("${opo.chat.top-k}")
    private final int topK;

    @Tool(name = "search_article", description = ""
            + "Searches the legal corpus and returns up to 5 text fragments, best match first, taken from the "
            + "articles in force today. "
            + "Use it when you do not know which article answers the question, or when the question does not name "
            + "one. If you already know the norm and the article number, use get_article instead. "
            + "Input: a short query with the key legal terms, in Spanish (not the whole question). If the results "
            + "do not help, rephrase the query and search again. "
            + "Output: 'results', a list of fragments with norm, article, versionDate and text. A fragment can be "
            + "only part of its article: use get_article to read the whole article. "
            + "An empty list means that nothing in the corpus matched: it is a valid answer, not an error, and it "
            + "does not mean the system failed. "
            + "On failure it returns isError=true with errorCategory, isRetryable and suggestion.")
    public ToolResponse searchArticle(
            @ToolParam(description = "Key legal terms to search for, in Spanish, for example 'plazo para presentar "
                    + "un recurso'. Must not be blank.") String query,
            ToolContext context) {
        return guarded(() -> {
            List<Hit> hits = search.search(new SearchFragmentsQuery(query, topK)).fragments();
            return respond(query, hits, context);
        });
    }

    @Tool(name = "get_article", description = ""
            + "Returns the complete text of one article, in the version in force today. "
            + "Use it when you know exactly which norm and article you need: the question names it, or a search "
            + "result points to it. If you do not know the article, use search_article instead. "
            + "Input: the norm, named as people usually name it, and the article number. "
            + "Output: 'results', the fragments of the article in order, each with norm, article, versionDate and "
            + "text. An empty list means that the article does not exist in force in the corpus: it is a valid "
            + "answer, not an error, and searching for another article would give a wrong answer. "
            + "If the norm or the number cannot be read (for example, the norm is not in the corpus), it returns an "
            + "error with errorCategory MALFORMED_INPUT: correct the arguments and call again, or use "
            + "search_article. "
            + "On other failures it returns isError=true with errorCategory, isRetryable and suggestion.")
    public ToolResponse getArticle(
            @ToolParam(description = "The norm as people name it, for example 'Ley 1/2000'. Must not be blank.")
            String norm,
            @ToolParam(description = "Only the article number, with bis/ter if it has one: '122' or '30 bis'. Do not "
                    + "write the word 'artículo'.") String article,
            ToolContext context) {
        return guarded(() -> {
            String reference = "art. " + article + " de " + norm;
            return switch (lookup.lookup(new LookupArticleQuery(reference))) {
                case LookupArticleResult.Found found -> respond(reference, found.fragments(), context);
                // The article asked for does not exist in force: a valid answer, not a failure.
                case LookupArticleResult.NotFound notFound -> respond(reference, List.of(), context);
                case LookupArticleResult.NoReference noReference -> ToolError.of(ErrorCategory.MALFORMED_INPUT,
                        "Could not read a norm and an article number from norm='" + norm + "', article='"
                                + article + "'.");
            };
        });
    }

    private static ToolResponse respond(String query, List<Hit> hits, ToolContext context) {
        consulted(context).addAll(hits);
        return new ToolResponse.Results(query, hits.stream()
                .map(hit -> new ToolResponse.Fragment(hit.norm(), hit.article(), hit.versionDate().toString(),
                        hit.text()))
                .toList());
    }

    @SuppressWarnings("unchecked")
    private static List<Hit> consulted(ToolContext context) {
        return (List<Hit>) context.getContext().get(CONSULTED);
    }

    /** Failures become a structured error; the message is ours, never the exception's text. */
    private static ToolResponse guarded(java.util.function.Supplier<ToolResponse> call) {
        try {
            return call.get();
        } catch (IllegalArgumentException e) {
            return ToolError.of(ErrorCategory.MALFORMED_INPUT, "The arguments of the call are not valid.");
        } catch (DataAccessException e) {
            return ToolError.of(ErrorCategory.UNAVAILABLE, "The article store did not answer.");
        } catch (RuntimeException e) {
            return ToolError.of(ErrorCategory.INTERNAL_ERROR, "The tool failed unexpectedly.");
        }
    }
}
