package io.github.alvarobem.opoagent.evals;

/** An article as the corpus names it: {@code norm} is the norm's name ("Ley 39/2015") and {@code article} its number. */
record ArticleKey(String norm, String article) {

    /** Parses {@code "Ley 39/2015#21"}. The article number is the text after the last {@code #}. */
    static ArticleKey parse(String text) {
        int cut = text.lastIndexOf('#');
        if (cut <= 0 || cut == text.length() - 1) {
            throw new IllegalArgumentException("Expected '<norm>#<article>' but was: " + text);
        }
        return new ArticleKey(text.substring(0, cut).strip(), text.substring(cut + 1).strip());
    }

    /** The same form {@link #parse} reads, for reports. */
    String label() {
        return norm + "#" + article;
    }
}
