package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.port.out.EmbeddingPort;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentEmbeddingStorePort;
import io.github.alvarobem.opoagent.rag.domain.Embedding;
import io.github.alvarobem.opoagent.rag.domain.FragmentToEmbed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmbedFragmentsServiceTests {

    private final FakeStore store = new FakeStore();
    private final FakeEmbedder embedder = new FakeEmbedder();
    private EmbedFragmentsService service = serviceWith(2);

    @Test
    void embedsEveryPendingFragmentInBatchesOfTheRequestedSize() {
        store.addPending(1, "a");
        store.addPending(2, "bb");
        store.addPending(3, "ccc");
        store.addPending(4, "dddd");
        store.addPending(5, "eeeee");

        var result = service.embed();

        assertThat(result.fragments()).isEqualTo(5);
        assertThat(embedder.batches).containsExactly(List.of("a", "bb"), List.of("ccc", "dddd"), List.of("eeeee"));
        assertThat(store.embedded.keySet()).containsExactly(1L, 2L, 3L, 4L, 5L);
        assertThat(store.embedded.get(3L).dimensions()).isEqualTo(3);
    }

    @Test
    void repeatingTheRunEmbedsNothingAndNeverCallsTheModel() {
        store.addPending(1, "a");
        service = serviceWith(10);
        service.embed();
        embedder.batches.clear();

        var result = service.embed();

        assertThat(result.fragments()).isZero();
        assertThat(embedder.batches).isEmpty();
    }

    @Test
    void afterACrashItOnlyEmbedsWhatIsStillPending() {
        store.addPending(1, "a");
        store.addPending(2, "bb");
        store.addPending(3, "ccc");
        embedder.failOnCall = 2;
        service = serviceWith(1);
        assertThatThrownBy(() -> service.embed()).isInstanceOf(IllegalStateException.class);
        assertThat(store.embedded.keySet()).containsExactly(1L);
        embedder.batches.clear();
        embedder.failOnCall = -1;

        var result = service.embed();

        assertThat(result.fragments()).isEqualTo(2);
        assertThat(embedder.batches).containsExactly(List.of("bb"), List.of("ccc"));
    }

    @Test
    void failsWhenTheModelReturnsAnotherNumberOfEmbeddingsThanFragments() {
        store.addPending(1, "a");
        store.addPending(2, "bb");
        embedder.dropLast = true;

        assertThatThrownBy(() -> service.embed())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("1 embeddings for 2 fragments");
        assertThat(store.embedded).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void theBatchSizeMustBePositive(int batchSize) {
        assertThatThrownBy(() -> serviceWith(batchSize)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("batchSize must be positive");
    }

    private EmbedFragmentsService serviceWith(int batchSize) {
        return new EmbedFragmentsService(store, embedder, new EmbedFragmentsSettings(batchSize));
    }

    private static final class FakeStore implements FragmentEmbeddingStorePort {

        final Map<Long, String> pending = new LinkedHashMap<>();
        final Map<Long, Embedding> embedded = new LinkedHashMap<>();

        void addPending(long id, String text) {
            pending.put(id, text);
        }

        @Override
        public List<FragmentToEmbed> findWithoutEmbedding(int limit) {
            return pending.entrySet().stream().limit(limit)
                    .map(entry -> new FragmentToEmbed(entry.getKey(), entry.getValue())).toList();
        }

        @Override
        public void saveEmbeddings(Map<Long, Embedding> embeddingByFragmentId) {
            embeddingByFragmentId.forEach((id, embedding) -> {
                pending.remove(id);
                embedded.put(id, embedding);
            });
        }
    }

    /** One vector per text, as long as the text. */
    private static final class FakeEmbedder implements EmbeddingPort {

        final List<List<String>> batches = new ArrayList<>();
        int failOnCall = -1;
        boolean dropLast;

        @Override
        public List<Embedding> embedFragments(List<String> texts) {
            batches.add(texts);
            if (batches.size() == failOnCall) {
                throw new IllegalStateException("model down");
            }
            var embeddings = texts.stream().map(text -> vector(text.length())).toList();
            return dropLast ? embeddings.subList(0, embeddings.size() - 1) : embeddings;
        }

        @Override
        public Embedding embedQuestion(String question) {
            throw new UnsupportedOperationException();
        }

        private static Embedding vector(int size) {
            var values = new float[size];
            IntStream.range(0, size).forEach(i -> values[i] = 1f);
            return new Embedding(values);
        }
    }
}
