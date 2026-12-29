package io.github.alvarobem.opoagent.rag.adapter.out.ai;

import io.github.alvarobem.opoagent.rag.application.port.out.EmbeddingPort;
import io.github.alvarobem.opoagent.rag.domain.Embedding;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.embedding.EmbeddingModel;

import java.util.List;

/**
 * Embeds with {@code multilingual-e5-small}. That model does not add its own prefixes: it was trained with
 * {@code "passage: "} before the text of what is stored and {@code "query: "} before what is asked, so this adapter
 * must add them. Wiring (bean, {@code @Component}) comes once the TODOs below are done.
 */
@RequiredArgsConstructor
class SpringAiEmbeddingAdapter implements EmbeddingPort {

    public static final String PASSAGE_PREFIX = "passage: ";
    public static final String QUERY_PREFIX = "query: ";
    private final EmbeddingModel model;

    @Override
    public List<Embedding> embedFragments(List<String> texts) {
        List<String> prefixedTexts = texts.stream().map(text -> PASSAGE_PREFIX + text).toList();
        return model.embed(prefixedTexts).stream().map(Embedding::new).toList();
    }

    @Override
    public Embedding embedQuestion(String question) {
        return new Embedding(model.embed(QUERY_PREFIX + question));
    }
}
