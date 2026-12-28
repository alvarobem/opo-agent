package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.command.IndexFragmentsCommand;
import io.github.alvarobem.opoagent.rag.application.port.in.IndexFragmentsUseCase;
import io.github.alvarobem.opoagent.rag.application.port.out.CorpusSourcePort;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentStorePort;
import io.github.alvarobem.opoagent.rag.application.result.IndexFragmentsResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Splits every version and replaces its stored fragments. Replacing, not adding, is what makes it safe to repeat
 * and to rerun with another size limit.
 */
@Service
@RequiredArgsConstructor
class IndexFragmentsService implements IndexFragmentsUseCase {

    private final CorpusSourcePort corpus;
    private final FragmentStorePort store;

    @Override
    public IndexFragmentsResult index(IndexFragmentsCommand command) {
        int versions = 0;
        int fragments = 0;
        for (var version : corpus.findAllVersions()) {
            var split = version.fragments(command.maxChars());
            store.replaceFragments(version, split);
            versions++;
            fragments += split.size();
        }
        return new IndexFragmentsResult(versions, fragments);
    }
}
