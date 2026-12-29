package io.github.alvarobem.opoagent.rag.application.port.out;

import io.github.alvarobem.opoagent.rag.domain.Embedding;
import io.github.alvarobem.opoagent.rag.domain.FragmentToEmbed;

import java.util.List;
import java.util.Map;

/** Keeps the embedding of each stored fragment. A fragment without one is waiting to be embedded. */
public interface FragmentEmbeddingStorePort {

    /** At most {@code limit} fragments that have no embedding, in a stable order. Empty when none is left. */
    List<FragmentToEmbed> findWithoutEmbedding(int limit);

    /** Stores the embedding of each fragment id. All of them or none. */
    void saveEmbeddings(Map<Long, Embedding> embeddingByFragmentId);
}
