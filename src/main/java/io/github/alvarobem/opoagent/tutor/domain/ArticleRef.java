package io.github.alvarobem.opoagent.tutor.domain;

/** Identifies one article of one norm, e.g. {@code Ley 39/2015} article {@code 21}. */
public record ArticleRef(String norma, String articulo) {

    public ArticleRef {
        norma = requireText(norma, "norma");
        articulo = requireText(articulo, "articulo");
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.strip();
    }
}
