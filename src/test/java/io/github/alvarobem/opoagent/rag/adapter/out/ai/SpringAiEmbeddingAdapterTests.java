package io.github.alvarobem.opoagent.rag.adapter.out.ai;

import io.github.alvarobem.opoagent.rag.domain.Embedding;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SpringAiEmbeddingAdapterTests {

    private final RecordingModel model = new RecordingModel();
    private final SpringAiEmbeddingAdapter adapter = new SpringAiEmbeddingAdapter(model);

    @Test
    void everyFragmentIsEmbeddedWithThePassagePrefixInOneCall() {
        adapter.embedFragments(List.of("Los plazos se cuentan por días.", "La resolución es expresa."));

        assertThat(model.calls).containsExactly(
                List.of("passage: Los plazos se cuentan por días.", "passage: La resolución es expresa."));
    }

    @Test
    void aQuestionIsEmbeddedWithTheQueryPrefix() {
        adapter.embedQuestion("¿Cómo se cuentan los plazos?");

        assertThat(model.calls).containsExactly(List.of("query: ¿Cómo se cuentan los plazos?"));
    }

    @Test
    void fragmentEmbeddingsComeBackInTheOrderOfTheTexts() {
        var embeddings = adapter.embedFragments(List.of("a", "bb", "ccc"));

        assertThat(embeddings).extracting(Embedding::dimensions).containsExactly(1, 2, 3);
    }

    @Test
    void theQuestionEmbeddingIsTheVectorTheModelReturned() {
        var embedding = adapter.embedQuestion("hola");

        // "query: hola" has 11 characters, and the stub answers one float per character.
        assertThat(embedding.dimensions()).isEqualTo(11);
    }

    /** Answers one vector per text whose size is the text length, and remembers what it was asked. */
    private static final class RecordingModel implements EmbeddingModel {

        final List<List<String>> calls = new ArrayList<>();

        @Override
        public EmbeddingResponse call(EmbeddingRequest request) {
            calls.add(request.getInstructions());
            var results = new ArrayList<org.springframework.ai.embedding.Embedding>();
            for (int i = 0; i < request.getInstructions().size(); i++) {
                var text = request.getInstructions().get(i);
                var vector = new float[text.startsWith("passage: ") ? text.length() - "passage: ".length()
                        : text.length()];
                java.util.Arrays.fill(vector, 0.5f);
                results.add(new org.springframework.ai.embedding.Embedding(vector, i));
            }
            return new EmbeddingResponse(results);
        }

        @Override
        public float[] embed(Document document) {
            throw new UnsupportedOperationException();
        }
    }
}
