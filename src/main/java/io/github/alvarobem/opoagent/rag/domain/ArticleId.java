package io.github.alvarobem.opoagent.rag.domain;

/**
 * What identifies one article: the short name of its norm ({@code Ley 39/2015}) and what names it inside the norm
 * ({@code 122}, {@code 30 bis}). {@link ArticleVersion#id()} produces it from what ingestion stored and
 * {@link ArticleReference#find} from what a person wrote, so both sides of a lookup are the same type.
 */
public record ArticleId(String norm, String article) {

    public ArticleId {
        norm = requireText(norm, "norm");
        article = requireText(article, "article");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.strip();
    }
}
