package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import io.github.alvarobem.opoagent.tutor.application.port.out.ModelCallPort;
import io.github.alvarobem.opoagent.tutor.domain.FinishReason;
import io.github.alvarobem.opoagent.tutor.domain.ModelReply;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;

@Component
class AnthropicModelCallAdapter implements ModelCallPort {

    private final ChatClient chatClient;

    AnthropicModelCallAdapter(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    @Override
    public ModelReply ask(String prompt) {
        ChatResponse response = chatClient.prompt().user(prompt).call().chatResponse();
        var finishReason = FinishReason.from(response.getResult().getMetadata().getFinishReason());
        var inputTokens = response.getMetadata().getUsage().getPromptTokens();
        var outputTokens = response.getMetadata().getUsage().getCompletionTokens();
        var message = response.getResult().getOutput().getText();
        return new ModelReply(message, finishReason, inputTokens, outputTokens);
    }
}
