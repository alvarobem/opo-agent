package io.github.alvarobem.opoagent.rag.domain;

import java.util.ArrayList;
import java.util.List;

/**
 * The text of one article as the BOE parser delivers it: one paragraph per line, the first line being the
 * article heading. Knows how to cut itself into fragments.
 */
public record ArticleText(String reference, String text) {

    public ArticleText {
        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException("An article needs a reference");
        }
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("An article needs text");
        }
    }

    /**
     * Cuts the article into fragments of at most {@code maxChars} characters, never inside a paragraph. An article
     * that fits stays whole. Otherwise consecutive paragraphs are grouped while the group, separators included,
     * stays within the limit. A single paragraph longer than the limit is the exception: it cannot be cut, so it
     * becomes a fragment of its own and passes the limit. Every fragment keeps this article's reference and its
     * position in order.
     * <p>
     * The paragraphs of a fragment are consecutive in the text, so a fragment is a plain slice of it and no
     * paragraph is copied on the way.
     */
    public List<Fragment> split(int maxChars) {
        var fragments = new ArrayList<Fragment>();
        int start = 0;
        int end = 0;
        int lineStart = 0;
        while (lineStart < text.length()) {
            int lineEnd = endOfLine(lineStart);
            if (end > start && lineEnd - start > maxChars) {
                fragments.add(new Fragment(reference, fragments.size(), text.substring(start, end)));
                start = lineStart;
            }
            end = lineEnd;
            lineStart = lineEnd + 1;
        }
        fragments.add(new Fragment(reference, fragments.size(), text.substring(start, end)));
        return fragments;
    }

    private int endOfLine(int from) {
        int newline = text.indexOf('\n', from);
        return newline < 0 ? text.length() : newline;
    }
}
