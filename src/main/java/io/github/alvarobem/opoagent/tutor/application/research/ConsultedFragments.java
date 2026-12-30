package io.github.alvarobem.opoagent.tutor.application.research;

import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleFragment;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ArticleSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Collects, for ONE research run, what the tools returned to the model. The run is checked against this and not
 * against what the model says it read (invariants 1 and 2). It holds per-request state, so it is created once per
 * run (it is not a singleton) and handed to the tools through the tool context: the tools add to it, the researcher
 * reads it back.
 */
public final class ConsultedFragments {

    private static final String CONTEXT_KEY = "consultedFragments";

    /** Tool calls may run in parallel; every access goes through the list's own lock. */
    private final List<ArticleFragment> fragments = Collections.synchronizedList(new ArrayList<>());

    /** The tool context entries that give the tools this collector. */
    public Map<String, Object> toContext() {
        return Map.of(CONTEXT_KEY, this);
    }

    /** The collector of the run a tool is serving. */
    public static ConsultedFragments from(Map<String, Object> toolContext) {
        Object found = toolContext.get(CONTEXT_KEY);
        if (found == null) {
            throw new IllegalStateException("The tool context has no collector of consulted fragments");
        }
        return ConsultedFragments.class.cast(found);
    }

    /** Records what a tool returned. */
    public void add(List<Hit> hits) {
        for (Hit hit : hits) {
            ArticleSource source = new ArticleSource(new ArticleRef(hit.norm(), hit.article()), hit.versionDate(),
                    hit.boeId());
            fragments.add(new ArticleFragment(source, hit.position(), hit.text()));
        }
    }

    /** The articles the model was given in this run, each assembled from its fragments. */
    public List<Article> articles() {
        List<ArticleFragment> snapshot;
        synchronized (fragments) {
            snapshot = List.copyOf(fragments);
        }
        return Article.assemble(snapshot);
    }
}
