package io.github.alvarobem.opoagent.ingestion.application.service;

import io.github.alvarobem.opoagent.ingestion.application.command.IngestNormCommand;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import io.github.alvarobem.opoagent.ingestion.application.port.out.ConsolidatedLegislationPort;
import io.github.alvarobem.opoagent.ingestion.application.port.out.IngestionProgressPort;
import io.github.alvarobem.opoagent.ingestion.application.port.out.NormStorePort;
import io.github.alvarobem.opoagent.ingestion.domain.Block;
import io.github.alvarobem.opoagent.ingestion.domain.BlockVersion;
import io.github.alvarobem.opoagent.ingestion.domain.NormIndex;
import io.github.alvarobem.opoagent.ingestion.domain.NormMetadata;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IngestNormServiceTests {

    private static final String NORM = "BOE-A-1978-31229";
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);
    private static final LocalDate D1978 = LocalDate.of(1978, 12, 29);
    private static final LocalDate D2011 = LocalDate.of(2011, 9, 27);

    private final FakeBoe boe = new FakeBoe();
    private final InMemoryStore store = new InMemoryStore();
    private final RecordingProgress progress = new RecordingProgress();
    private final Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
    private final IngestNormService service = new IngestNormService(boe, store, clock, progress);

    @Test
    void firstRunStoresTheNormAndEveryBlock() {
        boe.put(block("a1", "uno"));
        boe.put(block("a2", "dos"));

        var result = service.ingest(new IngestNormCommand(NORM));

        assertThat(result.normId()).isEqualTo(NORM);
        assertThat(result.blocksStored()).isEqualTo(2);
        assertThat(result.blocksUnchanged()).isZero();
        assertThat(store.norms).containsKey(NORM);
        assertThat(store.blocks).hasSize(2);
    }

    @Test
    void secondRunWithTheSameContentChangesNothing() {
        boe.put(block("a1", "uno"));
        service.ingest(new IngestNormCommand(NORM));
        var writesAfterFirstRun = store.blockWrites;

        var result = service.ingest(new IngestNormCommand(NORM));

        assertThat(result.blocksStored()).isZero();
        assertThat(result.blocksUnchanged()).isEqualTo(1);
        assertThat(store.blockWrites).isEqualTo(writesAfterFirstRun);
    }

    @Test
    void aNewNewestVersionIsStoredAndTheOldOneIsClosed() {
        boe.put(block("a135", "texto de 1978"));
        service.ingest(new IngestNormCommand(NORM));
        var first = version("texto de 1978", D1978);
        var second = version("texto de 2011", D2011);
        boe.put(Block.of("a135", "precepto", "Artículo 135", List.of(first, second)));

        var result = service.ingest(new IngestNormCommand(NORM));

        assertThat(result.blocksStored()).isEqualTo(1);
        var stored = store.blocks.get(NORM + "/a135").versions();
        assertThat(stored).hasSize(2);
        assertThat(stored.get(0).inForceUntil()).contains(D2011);
        assertThat(stored.get(1).inForceUntil()).isEmpty();
    }

    @Test
    void aVersionNotYetInForceIsStoredAndCountedAsPending() {
        var tomorrow = TODAY.plusDays(1);
        boe.put(Block.of("a1", "precepto", "Artículo 1", List.of(
                version("vigente", D1978),
                version("futuro", tomorrow))));

        var result = service.ingest(new IngestNormCommand(NORM));

        assertThat(result.pendingVersions()).isEqualTo(1);
        var stored = store.blocks.get(NORM + "/a1").versions();
        assertThat(stored).hasSize(2);
        assertThat(stored.get(0).inForceUntil()).contains(tomorrow);
    }

    @Test
    void aFailedAccessIsAnErrorAndNeverClosesOrDeletesWhatIsStored() {
        boe.put(block("a1", "uno"));
        service.ingest(new IngestNormCommand(NORM));
        var before = Map.copyOf(store.blocks);
        boe.put(block("a1", "uno cambiado"));
        boe.failOn = "a1";

        assertThatThrownBy(() -> service.ingest(new IngestNormCommand(NORM)))
                .isInstanceOf(BoeAccessException.class);

        assertThat(store.blocks).isEqualTo(before);
    }


    @Test
    void aBlockWhoseIndexDateIsAlreadyStoredIsNotFetchedAgain() {
        boe.put(block("a1", "uno"));
        boe.put(block("a2", "dos"));
        service.ingest(new IngestNormCommand(NORM));
        boe.fetched.clear();

        var result = service.ingest(new IngestNormCommand(NORM));

        assertThat(boe.fetched).isEmpty();
        assertThat(result.blocksUnchanged()).isEqualTo(2);
    }

    @Test
    void anInterruptedRunResumesWithoutRedoingFinishedBlocks() {
        boe.put(block("a1", "uno"));
        boe.put(block("a2", "dos"));
        boe.put(block("a3", "tres"));
        boe.failOn = "a2";
        assertThatThrownBy(() -> service.ingest(new IngestNormCommand(NORM))).isInstanceOf(BoeAccessException.class);
        boe.failOn = null;
        boe.fetched.clear();

        var result = service.ingest(new IngestNormCommand(NORM));

        assertThat(boe.fetched).containsExactly("a2", "a3");
        assertThat(result.blocksUnchanged()).isEqualTo(1);
        assertThat(result.blocksStored()).isEqualTo(2);
        assertThat(store.blocks).hasSize(3);
    }

    @Test
    void aBlockWithANewerIndexDateIsFetchedAgain() {
        boe.put(block("a1", "uno"));
        service.ingest(new IngestNormCommand(NORM));
        boe.put(block("a1", "uno"));
        boe.fetched.clear();

        service.ingest(new IngestNormCommand(NORM));

        assertThat(boe.fetched).containsExactly("a1");
    }

    @Test
    void aSkippedBlockStillCountsItsPendingVersions() {
        boe.put(Block.of("a1", "precepto", "Artículo 1", List.of(
                version("vigente", D1978), version("futuro", TODAY.plusDays(1)))));
        service.ingest(new IngestNormCommand(NORM));

        var result = service.ingest(new IngestNormCommand(NORM));

        assertThat(result.pendingVersions()).isEqualTo(1);
    }

    @Test
    void progressReportsTheTotalFirstAndEveryProcessedBlock() {
        boe.put(block("a1", "uno"));
        boe.put(block("a2", "dos"));
        boe.put(block("a3", "tres"));

        service.ingest(new IngestNormCommand(NORM));

        assertThat(progress.events).containsExactly(
                "start " + NORM + " 3", "block 1/3", "block 2/3", "block 3/3");
    }

    @Test
    void skippedBlocksCountAsProcessedInTheProgress() {
        boe.put(block("a1", "uno"));
        service.ingest(new IngestNormCommand(NORM));
        progress.events.clear();

        service.ingest(new IngestNormCommand(NORM));

        assertThat(progress.events).containsExactly("start " + NORM + " 1", "block 1/1");
    }

    private static BlockVersion version(String text, LocalDate from) {
        return BlockVersion.of(text, from, Optional.of(from), "BOE-A-X");
    }

    private static Block block(String id, String text) {
        return Block.of(id, "precepto", "Artículo " + id, List.of(version(text, D1978)));
    }

    private static final class RecordingProgress implements IngestionProgressPort {
        final List<String> events = java.util.Collections.synchronizedList(new java.util.ArrayList<>());

        @Override
        public void normStarted(String normId, String title, int totalBlocks) {
            events.add("start " + normId + " " + totalBlocks);
        }

        @Override
        public void blockProcessed(String normId, int processed, int totalBlocks) {
            events.add("block " + processed + "/" + totalBlocks);
        }
    }

    private static final class FakeBoe implements ConsolidatedLegislationPort {
        private final Map<String, Block> blocks = new java.util.LinkedHashMap<>();
        private final Map<String, LocalDate> indexDates = new HashMap<>();
        final List<String> fetched = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
        String failOn;

        void put(Block block) {
            blocks.put(block.id(), block);
            indexDates.merge(block.id(), D1978, (old, ignored) -> old.plusDays(1));
        }

        @Override
        public NormMetadata metadata(String normId) {
            return new NormMetadata(normId, "Constitución", "Constitución", D1978, Optional.of(D1978),
                    Instant.parse("2026-11-04T09:17:15Z"), false, false, "https://boe.es/x");
        }

        @Override
        public NormIndex index(String normId) {
            return new NormIndex(normId, blocks.keySet().stream()
                    .map(id -> new NormIndex.Entry(id, "t", indexDates.get(id))).toList());
        }

        @Override
        public Block block(String normId, String blockId) {
            fetched.add(blockId);
            if (blockId.equals(failOn)) {
                throw new BoeAccessException(Kind.UNAVAILABLE, "down");
            }
            return blocks.get(blockId);
        }
    }

    private static final class InMemoryStore implements NormStorePort {
        final Map<String, NormMetadata> norms = new java.util.concurrent.ConcurrentHashMap<>();
        final Map<String, Block> blocks = new java.util.concurrent.ConcurrentHashMap<>();
        final Map<String, LocalDate> sourceDates = new java.util.concurrent.ConcurrentHashMap<>();
        final java.util.concurrent.atomic.AtomicInteger writes = new java.util.concurrent.atomic.AtomicInteger();
        int blockWrites;

        @Override
        public void saveNorm(NormMetadata norm) {
            norms.put(norm.id(), norm);
        }

        @Override
        public Optional<Block> findBlock(String normId, String blockId) {
            return Optional.ofNullable(blocks.get(normId + "/" + blockId));
        }

        @Override
        public Optional<LocalDate> sourceUpdatedOn(String normId, String blockId) {
            return Optional.ofNullable(sourceDates.get(normId + "/" + blockId));
        }

        @Override
        public void saveBlock(String normId, Block block, LocalDate sourceUpdatedOn) {
            blockWrites = writes.incrementAndGet();
            blocks.put(normId + "/" + block.id(), block);
            if (sourceUpdatedOn != null) {
                sourceDates.put(normId + "/" + block.id(), sourceUpdatedOn);
            }
        }
    }
}
