package io.github.alvarobem.opoagent.ingestion.application.service;

import io.github.alvarobem.opoagent.ingestion.application.port.in.ListCorpusBlocksUseCase;
import io.github.alvarobem.opoagent.ingestion.application.port.out.CorpusReaderPort;
import io.github.alvarobem.opoagent.ingestion.application.result.ListCorpusBlocksResult;
import io.github.alvarobem.opoagent.ingestion.application.result.ListCorpusBlocksResult.BlockResult;
import io.github.alvarobem.opoagent.ingestion.application.result.ListCorpusBlocksResult.VersionResult;
import io.github.alvarobem.opoagent.ingestion.domain.NormBlock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
class ListCorpusBlocksService implements ListCorpusBlocksUseCase {

    private final CorpusReaderPort corpus;

    @Override
    public ListCorpusBlocksResult list() {
        return new ListCorpusBlocksResult(corpus.findAllBlocks().stream().map(ListCorpusBlocksService::toResult).toList());
    }

    private static BlockResult toResult(NormBlock normBlock) {
        var block = normBlock.block();
        var versions = block.versions().stream()
                .map(version -> new VersionResult(version.text(), version.publicationDate(), version.inForceFrom(),
                        version.inForceUntil(), version.amendingNormId(), version.contentHash()))
                .toList();
        return new BlockResult(normBlock.normId(), normBlock.normTitle(), block.id(), block.type(), block.title(),
                versions);
    }
}
