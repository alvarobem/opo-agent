package io.github.alvarobem.opoagent.rag.adapter.out.ingestion;

import io.github.alvarobem.opoagent.ingestion.application.result.ListCorpusBlocksResult;
import io.github.alvarobem.opoagent.ingestion.application.result.ListCorpusBlocksResult.BlockResult;
import io.github.alvarobem.opoagent.ingestion.application.result.ListCorpusBlocksResult.VersionResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class IngestionCorpusAdapterTests {

    private static final LocalDate D1978 = LocalDate.of(1978, 12, 29);
    private static final LocalDate D2011 = LocalDate.of(2011, 9, 27);

    @Test
    void everyVersionOfEveryBlockBecomesAnArticleVersion() {
        var block = new BlockResult("BOE-A-1978-31229", "Constitución Española", "a135", "precepto", "Artículo 135",
                List.of(new VersionResult("antes", D1978, Optional.of(D1978), Optional.of(D2011), "h1"),
                        new VersionResult("ahora", D2011, Optional.of(D2011), Optional.empty(), "h2")));
        var adapter = new IngestionCorpusAdapter(() -> new ListCorpusBlocksResult(List.of(block)));

        var versions = adapter.findAllVersions();

        assertThat(versions).hasSize(2);
        var first = versions.getFirst();
        assertThat(first.normId()).isEqualTo("BOE-A-1978-31229");
        assertThat(first.blockId()).isEqualTo("a135");
        assertThat(first.reference()).isEqualTo("Constitución Española · Artículo 135");
        assertThat(first.publicationDate()).isEqualTo(D1978);
        assertThat(first.contentHash()).isEqualTo("h1");
        assertThat(first.inForceFrom()).contains(D1978);
        assertThat(first.inForceUntil()).contains(D2011);
        assertThat(first.text()).isEqualTo("antes");
        assertThat(versions.getLast().inForceUntil()).isEmpty();
    }
}
