package io.github.alvarobem.opoagent.ingestion.application.service;

import io.github.alvarobem.opoagent.ingestion.application.command.IngestNormCommand;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException;
import io.github.alvarobem.opoagent.ingestion.application.port.out.BoeAccessException.Kind;
import io.github.alvarobem.opoagent.ingestion.application.port.out.ConsolidatedLegislationPort;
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
    private final IngestNormService service = new IngestNormService(boe, store,
            Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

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
        boe.failOn = "a1";

        assertThatThrownBy(() -> service.ingest(new IngestNormCommand(NORM)))
                .isInstanceOf(BoeAccessException.class);

        assertThat(store.blocks).isEqualTo(before);
    }

    private static BlockVersion version(String text, LocalDate from) {
        return BlockVersion.of(text, from, Optional.of(from), "BOE-A-X");
    }

    private static Block block(String id, String text) {
        return Block.of(id, "precepto", "Artículo " + id, List.of(version(text, D1978)));
    }

    private static final class FakeBoe implements ConsolidatedLegislationPort {
        private final Map<String, Block> blocks = new java.util.LinkedHashMap<>();
        String failOn;

        void put(Block block) {
            blocks.put(block.id(), block);
        }

        @Override
        public NormMetadata metadata(String normId) {
            return new NormMetadata(normId, "Constitución", "Constitución", D1978, Optional.of(D1978),
                    Instant.parse("2026-11-04T09:17:15Z"), false, false, "https://boe.es/x");
        }

        @Override
        public NormIndex index(String normId) {
            return new NormIndex(normId, blocks.keySet().stream()
                    .map(id -> new NormIndex.Entry(id, "t", D1978)).toList());
        }

        @Override
        public Block block(String normId, String blockId) {
            if (blockId.equals(failOn)) {
                throw new BoeAccessException(Kind.UNAVAILABLE, "down");
            }
            return blocks.get(blockId);
        }
    }

    private static final class InMemoryStore implements NormStorePort {
        final Map<String, NormMetadata> norms = new HashMap<>();
        final Map<String, Block> blocks = new HashMap<>();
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
        public void saveBlock(String normId, Block block) {
            blockWrites++;
            blocks.put(normId + "/" + block.id(), block);
        }
    }
}
