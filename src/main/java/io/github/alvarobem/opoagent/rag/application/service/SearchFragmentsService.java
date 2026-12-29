package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.port.in.SearchFragmentsUseCase;
import io.github.alvarobem.opoagent.rag.application.port.out.FullTextSearchPort;
import io.github.alvarobem.opoagent.rag.application.port.out.VectorSearchPort;
import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.rag.domain.ReciprocalRankFusion;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import io.github.alvarobem.opoagent.rag.domain.SearchMode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Searches what is in force today. The date comes from the injected clock, never from the caller. The mode says
 * which search answers: full text, vector, or both fused with Reciprocal Rank Fusion (each search asked for
 * {@code topK}, the fusion cut to {@code topK}).
 */
@Service
@RequiredArgsConstructor
class SearchFragmentsService implements SearchFragmentsUseCase {

    private final FullTextSearchPort fullText;
    private final VectorSearchPort vector;
    private final ReciprocalRankFusion fusion;
    private final SearchMode mode;
    private final Clock clock;

    @Override
    public SearchFragmentsResult search(SearchFragmentsQuery query) {
        var today = LocalDate.now(clock);
        var found = switch (mode) {
            case FULLTEXT -> fullText.search(query.text(), query.topK(), today);
            case VECTOR -> vector.search(query.text(), query.topK(), today);
            case HYBRID -> fusion.fuse(
                            fullText.search(query.text(), query.topK(), today),
                            vector.search(query.text(), query.topK(), today))
                    .stream().limit(query.topK()).toList();
        };
        return new SearchFragmentsResult(found.stream().map(SearchFragmentsService::toHit).toList());
    }

    private static Hit toHit(RetrievedFragment fragment) {
        return new Hit(fragment.norm(), fragment.article(), fragment.versionDate(), fragment.boeId(),
                fragment.text(), fragment.position(), fragment.rank());
    }
}
