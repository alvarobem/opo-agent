package io.github.alvarobem.opoagent.ingestion.adapter.out.persistence;

import io.github.alvarobem.opoagent.ingestion.application.port.out.CorpusReaderPort;
import io.github.alvarobem.opoagent.ingestion.application.port.out.NormStorePort;
import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.BlockVersion;
import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;
import io.github.alvarobem.opoagent.support.PostgresTestConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Import(PostgresTestConfiguration.class)
class JdbcCorpusReaderAdapterTests {

    private static final LocalDate D1978 = LocalDate.of(1978, 12, 29);
    private static final LocalDate D2011 = LocalDate.of(2011, 9, 27);

    @Autowired
    NormStorePort store;

    @Autowired
    CorpusReaderPort reader;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void cleanTables() {
        jdbc.execute("truncate table block_version, block, norm restart identity cascade");
    }

    @Test
    void anEmptyDatabaseHasNoBlocks() {
        assertThat(reader.findAllBlocks()).isEmpty();
    }

    @Test
    void readsEveryBlockOfEveryNormWithItsVersionsInOrder() {
        store.saveNorm(metadata("BOE-A-1978-31229", "Constitución Española"));
        store.saveNorm(metadata("BOE-A-2015-10565", "Ley 39/2015"));
        var old = BlockVersion.of("Artículo 135\nantes", D1978, Optional.of(D1978), "BOE-A-1978-31229");
        var current = BlockVersion.of("Artículo 135\nahora", D2011, Optional.of(D2011), "BOE-A-2011-15210");
        store.saveBlock("BOE-A-1978-31229", Block.of("a135", "precepto", "Artículo 135", List.of(old, current)), D2011);
        store.saveBlock("BOE-A-1978-31229", Block.of("a14", "precepto", "Artículo 14",
                List.of(BlockVersion.of("Artículo 14\ntexto", D1978, Optional.empty(), "BOE-A-1978-31229"))), D1978);
        store.saveBlock("BOE-A-2015-10565", Block.of("a1", "precepto", "Artículo 1",
                List.of(BlockVersion.of("Artículo 1\nley", D2011, Optional.of(D2011), "BOE-A-2015-10565"))), D2011);

        var blocks = reader.findAllBlocks();

        assertThat(blocks).extracting(b -> b.normId() + "/" + b.block().id())
                .containsExactly("BOE-A-1978-31229/a135", "BOE-A-1978-31229/a14", "BOE-A-2015-10565/a1");
        assertThat(blocks.getFirst().normTitle()).isEqualTo("Constitución Española");
        assertThat(blocks.getFirst().block().versions()).extracting(BlockVersion::text)
                .containsExactly("Artículo 135\nantes", "Artículo 135\nahora");
        assertThat(blocks.getFirst().block().versions().getFirst().inForceUntil()).contains(D2011);
        assertThat(blocks.get(1).block().versions().getFirst().inForceFrom()).isEmpty();
    }

    private static NormMetadata metadata(String id, String title) {
        return new NormMetadata(id, title, "Ley", D1978, Optional.of(D1978), Instant.parse("2026-01-01T00:00:00Z"),
                false, false, "https://example.org/" + id);
    }
}
