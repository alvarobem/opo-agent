package io.github.alvarobem.opoagent.rag.domain;

import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A direct reference to one article of one norm, as a person writes it in a question: "art. 122 de la 39/2015".
 * {@code norm} is the short name the corpus stores ({@code Ley 39/2015}) and {@code article} what identifies the
 * article inside it ({@code 122}, {@code 30 bis}), both as {@link ArticleVersion#normName()} and
 * {@link ArticleVersion#article()} produce them.
 *
 * <p>{@link #find} recognises a reference only when it is unambiguous: exactly one article and exactly one norm in
 * the text. Anything else (no norm, two articles, "artículos 21 y 22") is not a reference and the question goes to the
 * search, because guessing would answer from the wrong article.
 */
public record ArticleReference(String norm, String article) {

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
            | Pattern.UNICODE_CHARACTER_CLASS;

    /**
     * "art. 122", "artículo 30 bis". The number must end there: "12a" and "1.5" are not article numbers. The plural
     * "artículos" does not match, so a question about several articles is not a reference.
     */
    private static final Pattern ARTICLE = Pattern.compile(
            "\\bart(?:[íi]culo)?\\.?\\s*(\\d+)"
                    + "(?:\\s+(bis|ter|qu[aá]ter|quinquies|sexies|septies|octies|nonies|decies))?"
                    + "(?!\\w)(?![.,]\\d)", FLAGS);

    /** "Ley 39/2015". */
    private static final Pattern LAW = Pattern.compile("\\bley\\s+(\\d{1,4}/\\d{4})(?!\\w)", FLAGS);

    /**
     * "de la 39/2015": a bare number and year is read as a law only after "la". "el 39/2015" would be a decree and
     * a number alone could be anything, so neither is guessed.
     */
    private static final Pattern BARE_LAW = Pattern.compile("\\bla\\s+(\\d{1,4}/\\d{4})(?!\\w)", FLAGS);

    /** The usual names of the norms of the initial corpus. */
    private static final Pattern ALIAS = Pattern.compile(
            "(?<!\\w)(lpac|lrjsp|ce|constituci[óo]n(?:\\s+espa[ñn]ola)?)(?!\\w)", FLAGS);

    public ArticleReference {
        norm = requireText(norm, "norm");
        article = requireText(article, "article");
    }

    /** The one article of one norm that {@code text} names, or empty when it names none or is ambiguous. */
    public static Optional<ArticleReference> find(String text) {
        if (text == null) {
            return Optional.empty();
        }
        Set<String> articles = new LinkedHashSet<>();
        for (Matcher m = ARTICLE.matcher(text); m.find(); ) {
            articles.add(m.group(2) == null ? m.group(1) : m.group(1) + " " + m.group(2).toLowerCase());
        }
        Set<String> norms = new LinkedHashSet<>();
        for (Matcher m = LAW.matcher(text); m.find(); ) {
            norms.add("Ley " + m.group(1));
        }
        for (Matcher m = BARE_LAW.matcher(text); m.find(); ) {
            norms.add("Ley " + m.group(1));
        }
        for (Matcher m = ALIAS.matcher(text); m.find(); ) {
            norms.add(canonicalName(m.group(1).toLowerCase()));
        }
        if (articles.size() != 1 || norms.size() != 1) {
            return Optional.empty();
        }
        return Optional.of(new ArticleReference(norms.iterator().next(), articles.iterator().next()));
    }

    private static String canonicalName(String alias) {
        return switch (alias) {
            case "lpac" -> "Ley 39/2015";
            case "lrjsp" -> "Ley 40/2015";
            default -> "Constitución Española";
        };
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return value.strip();
    }
}
