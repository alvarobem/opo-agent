package io.github.alvarobem.opoagent.ingestion.application.service;

import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.BlockVersion;
import io.github.alvarobem.opoagent.ingestion.domain.NormBlock;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ListCorpusBlocksServiceTests {

    private static final LocalDate D1978 = LocalDate.of(1978, 12, 29);
    private static final LocalDate D2011 = LocalDate.of(2011, 9, 27);

    @Test
    void listsEveryBlockWithItsNormAndAllItsVersions() {
        var first = BlockVersion.of("Artículo 135\nantes", D1978, Optional.of(D1978), "BOE-A-1978-31229");
        var second = BlockVersion.of("Artículo 135\nahora", D2011, Optional.of(D2011), "BOE-A-2011-15210");
        var block = Block.of("a135", "precepto", "Artículo 135", List.of(first, second));
        var service = new ListCorpusBlocksService(
                () -> List.of(new NormBlock("BOE-A-1978-31229", "Constitución Española", block)));

        var result = service.list();

        assertThat(result.blocks()).hasSize(1);
        var listed = result.blocks().getFirst();
        assertThat(listed.normId()).isEqualTo("BOE-A-1978-31229");
        assertThat(listed.normTitle()).isEqualTo("Constitución Española");
        assertThat(listed.blockId()).isEqualTo("a135");
        assertThat(listed.type()).isEqualTo("precepto");
        assertThat(listed.title()).isEqualTo("Artículo 135");
        assertThat(listed.versions()).hasSize(2);
        var firstListed = listed.versions().getFirst();
        assertThat(firstListed.text()).isEqualTo("Artículo 135\nantes");
        assertThat(firstListed.publicationDate()).isEqualTo(D1978);
        assertThat(firstListed.inForceFrom()).contains(D1978);
        assertThat(firstListed.inForceUntil()).contains(D2011);
        assertThat(firstListed.amendingNormId()).isEqualTo("BOE-A-1978-31229");
        assertThat(firstListed.contentHash()).isEqualTo(first.contentHash());
        assertThat(listed.versions().getLast().inForceUntil()).isEmpty();
    }

    @Test
    void anEmptyCorpusListsNothing() {
        assertThat(new ListCorpusBlocksService(List::of).list().blocks()).isEmpty();
    }
}
