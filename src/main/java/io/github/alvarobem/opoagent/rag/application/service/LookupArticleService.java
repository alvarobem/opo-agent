package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.port.in.LookupArticleUseCase;
import io.github.alvarobem.opoagent.rag.application.port.out.ArticleLookupPort;
import io.github.alvarobem.opoagent.rag.application.query.LookupArticleQuery;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.rag.domain.ArticleReference;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Looks up what is in force today. The date comes from the injected clock, never from the caller. */
@Service
@RequiredArgsConstructor
class LookupArticleService implements LookupArticleUseCase {

    private final ArticleLookupPort lookup;
    private final Clock clock;

    @Override
    public LookupArticleResult lookup(LookupArticleQuery query) {
        Optional<ArticleReference> reference = ArticleReference.find(query.text());
        if (reference.isEmpty()) {
            return new LookupArticleResult.NoReference();
        }
        List<RetrievedFragment> found = lookup.find(reference.get().id(), LocalDate.now(clock));
        if (found.isEmpty()) {
            return new LookupArticleResult.NotFound();
        }
        return new LookupArticleResult.Found(found.stream().map(LookupArticleService::toHit).toList());
    }

    private static Hit toHit(RetrievedFragment fragment) {
        return new Hit(fragment.norm(), fragment.article(), fragment.versionDate(), fragment.boeId(),
                fragment.text(), fragment.position(), fragment.rank());
    }
}
