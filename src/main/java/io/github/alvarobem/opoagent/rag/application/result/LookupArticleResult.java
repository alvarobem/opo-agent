package io.github.alvarobem.opoagent.rag.application.result;

import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;

import java.util.List;

/**
 * The three ways a direct lookup can end, so a caller never has to read an empty list as one of them:
 * <ul>
 *   <li>{@link NoReference}: the text does not name exactly one article of one norm. Nothing was looked up and the
 *       caller should search instead.</li>
 *   <li>{@link NotFound}: it names one, but no version of it is in force in the corpus. The caller must not search:
 *       the person asked for that article, and another one would be a wrong answer.</li>
 *   <li>{@link Found}: every fragment of the article in force, in order. {@link Hit#rank()} is 0 because nothing was
 *       ranked.</li>
 * </ul>
 */
public sealed interface LookupArticleResult {

    record NoReference() implements LookupArticleResult {
    }

    record NotFound() implements LookupArticleResult {
    }

    record Found(List<Hit> fragments) implements LookupArticleResult {

        public Found {
            if (fragments.isEmpty()) {
                throw new IllegalArgumentException("A found article has fragments");
            }
            fragments = List.copyOf(fragments);
        }
    }
}
