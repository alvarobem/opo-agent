package io.github.alvarobem.opoagent.rag.application.port.out;

import io.github.alvarobem.opoagent.rag.domain.Embedding;

import java.util.List;

/**
 * Turns text into vectors. Fragments and questions are two methods, not one with a flag, because the model treats
 * them differently and mixing them up silently makes retrieval worse instead of failing.
 */
public interface EmbeddingPort {

    /** One embedding per text, in the same order. For the text of stored fragments. */
    List<Embedding> embedFragments(List<String> texts);

    /** The embedding of what the user asks. Comparable with the ones from {@link #embedFragments}. */
    Embedding embedQuestion(String question);
}
