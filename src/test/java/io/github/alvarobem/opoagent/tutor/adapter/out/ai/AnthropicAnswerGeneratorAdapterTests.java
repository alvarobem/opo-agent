package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import io.github.alvarobem.opoagent.tutor.adapter.out.ai.dto.CitedAnswerDto;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.core.io.ByteArrayResource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Stubbed model: no API key, no network. The JSON below is the contract of {@link io.github.alvarobem.opoagent.tutor.adapter.out.ai.dto.CitedAnswerDto}. */
class AnthropicAnswerGeneratorAdapterTests {

    @Test
    void mapsTheStructuredReplyToAModelAnswer() {
        var adapter = adapterReplying("""
                {"answer": "tres meses", "citations": [{"norm": "Ley 39/2015", "article": "21"}]}
                """, "end_turn");

        ModelAnswer answer = adapter.generate("¿plazo?", List.of());

        assertThat(answer).isEqualTo(new ModelAnswer("tres meses", List.of(new ArticleRef("Ley 39/2015", "21"))));
    }

    @Test
    void anEmptyCitationListIsAValidReply() {
        var adapter = adapterReplying("""
                {"answer": "no hay base en los articulos", "citations": []}
                """, "end_turn");

        assertThat(adapter.generate("¿plazo?", List.of()).citedArticles()).isEmpty();
    }

    @Test
    void doesNotParseAReplyThatDidNotFinish() {
        var adapter = adapterReplying("{\"answer\": \"tres me", "max_tokens");

        assertThatThrownBy(() -> adapter.generate("¿plazo?", List.of()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("did not finish");
    }

    private static AnthropicAnswerGeneratorAdapter adapterReplying(String json, String finishReason) {
        ChatModel model = prompt -> ChatResponse.builder()
                .generations(List.of(new Generation(new AssistantMessage(json),
                        ChatGenerationMetadata.builder().finishReason(finishReason).build())))
                .build();
        return new AnthropicAnswerGeneratorAdapter(ChatClient.builder(model).build(),
                new CitedAnswerPrompt(new ByteArrayResource("test prompt".getBytes())),
                new BeanOutputConverter<>(CitedAnswerDto.class));
    }
}
