package io.github.alvarobem.opoagent.rag.adapter.out.ingestion;

import io.github.alvarobem.opoagent.ingestion.application.port.in.ListCorpusBlocksUseCase;
import io.github.alvarobem.opoagent.rag.application.port.out.CorpusSourcePort;
import io.github.alvarobem.opoagent.rag.domain.ArticleVersion;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Reads the corpus through ingestion's input port: this module never touches ingestion's tables. Only blocks of
 * type {@code precepto} (articles and provisions) are indexed: headings, signatures and the preamble cannot be
 * cited as an article and would only add noise to the search.
 */
@Component
@RequiredArgsConstructor
class IngestionCorpusAdapter implements CorpusSourcePort {

    private static final String CITABLE_BLOCK_TYPE = "precepto";

    private final ListCorpusBlocksUseCase ingestion;

    @Override
    public List<ArticleVersion> findAllVersions() {
        return ingestion.list().blocks().stream()
                .filter(block -> CITABLE_BLOCK_TYPE.equals(block.type()))
                .flatMap(block -> block.versions().stream().map(version -> new ArticleVersion(
                        block.normId(), block.normTitle(), block.blockId(), block.title(),
                        version.publicationDate(), version.amendingNormId(), version.contentHash(),
                        version.inForceFrom(), version.inForceUntil(), version.text())))
                .toList();
    }
}
