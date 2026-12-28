package io.github.alvarobem.opoagent.ingestion.adapter.out.persistence;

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
class JdbcNormStoreAdapterTests {

    private static final String NORM = "BOE-A-1978-31229";
    private static final LocalDate D1978 = LocalDate.of(1978, 12, 29);
    private static final LocalDate D2011 = LocalDate.of(2011, 9, 27);

    @Autowired
    NormStorePort store;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void cleanTables() {
        jdbc.execute("truncate table block_version, block, norm restart identity cascade");
        store.saveNorm(metadata("Constitución Española"));
    }

    @Test
    void aStoredBlockIsRebuiltEqualToTheOriginal() {
        var block = Block.of("a135", "precepto", "Artículo 135", List.of(
                version("texto de 1978", D1978), version("texto de 2011", D2011)));

        store.saveBlock(NORM, block, null);

        assertThat(store.findBlock(NORM, "a135")).contains(block);
    }

    @Test
    void theIndexDateIsStoredWithTheBlockAndRefreshedOnTheNextSave() {
        var block = Block.of("a1", "precepto", "Artículo 1", List.of(version("uno", D1978)));
        assertThat(store.sourceUpdatedOn(NORM, "a1")).isEmpty();

        store.saveBlock(NORM, block, D1978);
        assertThat(store.sourceUpdatedOn(NORM, "a1")).contains(D1978);

        store.saveBlock(NORM, block, D2011);
        assertThat(store.sourceUpdatedOn(NORM, "a1")).contains(D2011);
    }

    @Test
    void aBlockStoredWithoutAnIndexDateHasNoSourceDate() {
        store.saveBlock(NORM, Block.of("a1", "precepto", "Artículo 1", List.of(version("uno", D1978))), null);

        assertThat(store.sourceUpdatedOn(NORM, "a1")).isEmpty();
    }

    @Test
    void anUnknownBlockIsAbsent() {
        assertThat(store.findBlock(NORM, "a999")).isEmpty();
    }

    @Test
    void savingTheSameContentTwiceKeepsTheRowCounts() {
        var block = Block.of("a1", "precepto", "Artículo 1", List.of(version("uno", D1978)));
        store.saveBlock(NORM, block, null);
        var before = counts();

        store.saveNorm(metadata("Constitución Española"));
        store.saveBlock(NORM, block, null);

        assertThat(counts()).isEqualTo(before).containsExactly(1, 1, 1);
    }

    @Test
    void aNewNewestVersionClosesTheOldOneAndIsAdded() {
        store.saveBlock(NORM, Block.of("a135", "precepto", "Artículo 135", List.of(version("texto de 1978", D1978))), null);

        store.saveBlock(NORM, Block.of("a135", "precepto", "Artículo 135", List.of(
                version("texto de 1978", D1978), version("texto de 2011", D2011))), null);

        var versions = store.findBlock(NORM, "a135").orElseThrow().versions();
        assertThat(versions).hasSize(2);
        assertThat(versions.get(0).inForceUntil()).contains(D2011);
        assertThat(versions.get(1).inForceUntil()).isEmpty();
        assertThat(counts()).containsExactly(1, 1, 2);
    }

    @Test
    void aVersionWithoutKnownDatesIsStoredWithoutInventingThem() {
        var undated = BlockVersion.of("sin fecha", D1978, Optional.empty(), "BOE-A-X");
        store.saveBlock(NORM, Block.of("a2", "precepto", "Artículo 2", List.of(undated)), null);

        var stored = store.findBlock(NORM, "a2").orElseThrow().versions().get(0);

        assertThat(stored.inForceFrom()).isEmpty();
        assertThat(stored.inForceUntil()).isEmpty();
    }

    @Test
    void updatingTheNormMetadataKeepsOneRowAndTheNewValues() {
        store.saveNorm(metadata("Título corregido"));

        assertThat(jdbc.queryForObject("select count(*) from norm", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select title from norm where boe_id = ?", String.class, NORM))
                .isEqualTo("Título corregido");
    }

    private List<Integer> counts() {
        return List.of(
                jdbc.queryForObject("select count(*) from norm", Integer.class),
                jdbc.queryForObject("select count(*) from block", Integer.class),
                jdbc.queryForObject("select count(*) from block_version", Integer.class));
    }

    private static BlockVersion version(String text, LocalDate from) {
        return BlockVersion.of(text, from, Optional.of(from), "BOE-A-X");
    }

    private static NormMetadata metadata(String title) {
        return new NormMetadata(NORM, title, "Constitución", D1978, Optional.of(D1978),
                Instant.parse("2026-11-04T09:17:15Z"), false, false, "https://boe.es/x");
    }
}
