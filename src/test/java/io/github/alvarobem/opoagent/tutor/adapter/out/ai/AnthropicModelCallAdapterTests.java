package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import io.github.alvarobem.opoagent.tutor.domain.FinishReason;
import io.github.alvarobem.opoagent.tutor.domain.ModelReply;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Stubbed model: no API key, no network. */
class AnthropicModelCallAdapterTests {

    @Test
    void mapsTextTokensAndAKnownFinishReason() {
        AnthropicModelCallAdapter adapter = adapterReplying("Hola", "end_turn", 8, 12);

        ModelReply reply = adapter.ask("hola");

        assertThat(reply.text()).isEqualTo("Hola");
        assertThat(reply.finishReason()).isEqualTo(FinishReason.Known.END_TURN);
        assertThat(reply.inputTokens()).isEqualTo(8);
        assertThat(reply.outputTokens()).isEqualTo(12);
    }

    @Test
    void keepsTheRawValueWhenTheFinishReasonIsNotKnown() {
        AnthropicModelCallAdapter adapter = adapterReplying("Hola", "something_new", 8, 12);

        assertThat(adapter.ask("hola").finishReason()).isEqualTo(new FinishReason.Unknown("something_new"));
    }

    private static AnthropicModelCallAdapter adapterReplying(String text, String finishReason, int in, int out) {
        ChatModel model = prompt -> ChatResponse.builder()
                .generations(List.of(new Generation(new AssistantMessage(text),
                        ChatGenerationMetadata.builder().finishReason(finishReason).build())))
                .metadata(ChatResponseMetadata.builder().usage(new DefaultUsage(in, out)).build())
                .build();
        return new AnthropicModelCallAdapter(ChatClient.builder(model).build());
    }
}
