package io.github.alvarobem.opoagent.rag.adapter.out.ingestion;

import io.github.alvarobem.opoagent.ingestion.application.port.in.ListCorpusBlocksUseCase;
import io.github.alvarobem.opoagent.rag.application.port.out.CorpusSourcePort;
import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/** Reads the corpus through ingestion's input port: this module never touches ingestion's tables. */
@Component
@RequiredArgsConstructor
class IngestionCorpusAdapter implements CorpusSourcePort {

    private final ListCorpusBlocksUseCase ingestion;

    @Override
    public List<ArticleVersion> findAllVersions() {
        return ingestion.list().blocks().stream()
                .flatMap(block -> block.versions().stream().map(version -> new ArticleVersion(
                        block.normId(), block.normTitle(), block.blockId(), block.title(),
                        version.publicationDate(), version.contentHash(), version.inForceFrom(),
                        version.inForceUntil(), version.text())))
                .toList();
    }
}
