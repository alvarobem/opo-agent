package io.github.alvarobem.opoagent.rag.application.query;

/**
 * What a caller may ask: the text of a question that may name an article directly ("art. 122 de la 39/2015"). As in
 * {@link SearchFragmentsQuery}, the date is not part of the query: only what is in force today is looked up.
 */
public record LookupArticleQuery(String text) {

    public LookupArticleQuery {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("A lookup needs text");
        }
        text = text.strip();
    }
}
