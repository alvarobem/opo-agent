package io.github.alvarobem.opoagent.tutor.domain;

import java.util.Objects;

/**
 * A piece of an article as the tools returned it.
 *
 * @param source   the article and version the piece belongs to
 * @param position place of the piece inside its article, starting at 0
 * @param text     the text of the piece
 */
public record ArticleFragment(ArticleSource source, int position, String text) {

    public ArticleFragment {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(text, "text");
    }
}
