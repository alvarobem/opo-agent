package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.port.in.SearchFragmentsUseCase;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentSearchPort;
import io.github.alvarobem.opoagent.rag.application.query.SearchFragmentsQuery;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.rag.domain.RetrievedFragment;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;

/** Searches what is in force today. The date comes from the injected clock, never from the caller. */
@Service
@RequiredArgsConstructor
class SearchFragmentsService implements SearchFragmentsUseCase {

    private final FragmentSearchPort search;
    private final Clock clock;

    @Override
    public SearchFragmentsResult search(SearchFragmentsQuery query) {
        var found = search.search(query.text(), query.topK(), LocalDate.now(clock));
        return new SearchFragmentsResult(found.stream().map(SearchFragmentsService::toHit).toList());
    }

    private static Hit toHit(RetrievedFragment fragment) {
        return new Hit(fragment.norm(), fragment.article(), fragment.versionDate(), fragment.boeId(),
                fragment.text(), fragment.position(), fragment.rank());
    }
}
