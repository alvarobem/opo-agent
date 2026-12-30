package io.github.alvarobem.opoagent.rag.application.service;

import io.github.alvarobem.opoagent.rag.application.port.in.EmbedFragmentsUseCase;
import io.github.alvarobem.opoagent.rag.application.port.out.EmbeddingPort;
import io.github.alvarobem.opoagent.rag.application.port.out.FragmentEmbeddingStorePort;
import io.github.alvarobem.opoagent.rag.application.result.EmbedFragmentsResult;
import io.github.alvarobem.opoagent.rag.domain.Embedding;
import io.github.alvarobem.opoagent.rag.domain.FragmentToEmbed;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;

/**
 * Embeds in batches, saving each batch before taking the next. What is saved is never taken again, so repeating
 * the run does nothing and a crash loses at most one batch.
 */
@Service
@RequiredArgsConstructor
class EmbedFragmentsService implements EmbedFragmentsUseCase {

    private final FragmentEmbeddingStorePort store;
    private final EmbeddingPort embedder;

    private final EmbedFragmentsSettings settings;

    @Override
    public EmbedFragmentsResult embed() {
        int embedded = 0;
        for (var batch = store.findWithoutEmbedding(settings.batchSize()); !batch.isEmpty();
             batch = store.findWithoutEmbedding(settings.batchSize())) {
            store.saveEmbeddings(embedBatch(batch));
            embedded += batch.size();
        }
        return new EmbedFragmentsResult(embedded);
    }

    private LinkedHashMap<Long, Embedding> embedBatch(List<FragmentToEmbed> batch) {
        var embeddings = embedder.embedFragments(batch.stream().map(FragmentToEmbed::text).toList());
        if (embeddings.size() != batch.size()) {
            throw new IllegalStateException("The model returned %d embeddings for %d fragments"
                    .formatted(embeddings.size(), batch.size()));
        }
        var byId = new LinkedHashMap<Long, Embedding>();
        for (int i = 0; i < batch.size(); i++) {
            byId.put(batch.get(i).id(), embeddings.get(i));
        }
        return byId;
    }
}
