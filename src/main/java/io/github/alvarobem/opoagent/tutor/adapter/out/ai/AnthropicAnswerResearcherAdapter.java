package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import io.github.alvarobem.opoagent.tutor.adapter.out.ai.dto.CitedAnswerDto;
import io.github.alvarobem.opoagent.tutor.application.port.out.AnswerResearcherPort;
import io.github.alvarobem.opoagent.tutor.application.research.ConsultedFragments;
import io.github.alvarobem.opoagent.tutor.domain.FinishReason;
import io.github.alvarobem.opoagent.tutor.domain.ResearchedAnswer;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.AdvisorParams;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Runs the model with its two search tools and drives the loop by hand, so that each turn is visible: the model is
 * called, and what to do next is decided only from why it stopped ({@link FinishReason#loopDecision()}), never from
 * its text. The iteration cap is a safety net, not the way the loop normally ends.
 */
@Component
@RequiredArgsConstructor
class AnthropicAnswerResearcherAdapter implements AnswerResearcherPort {

    private static final Logger log = LoggerFactory.getLogger(AnthropicAnswerResearcherAdapter.class);

    private final ChatClient chatClient;
    private final ToolCallingManager toolCallingManager;
    private final ResearchTools tools;
    private final CitedAnswerPrompt prompt;
    private final BeanOutputConverter<CitedAnswerDto> converter;

    @Value("${opo.chat.max-tool-iterations}")
    private final int maxIterations;

    @Override
    public ResearchedAnswer research(String question) {
        // Per-request state: what the tools return is collected here, outside the singleton tools.
        // A fresh collector per request, not a singleton: it holds what this run's tools returned.
        ConsultedFragments consulted = new ConsultedFragments();
        ToolCallingChatOptions options = ToolCallingChatOptions.builder()
                .toolCallbacks(tools.callbacks())
                .toolContext(consulted.toContext())
                .build();
        List<Message> history = List.of(
                new SystemMessage(prompt.system() + "\n\nThe output format is " + converter.getFormat() + "."),
                new UserMessage(question));

        for (int turn = 1; turn <= maxIterations; turn++) {
            Prompt current = new Prompt(history, options);
            ChatResponse response = chatClient.prompt(current)
                    .advisors(AdvisorParams.toolCallingAdvisorAutoRegister(false))
                    .call().chatResponse();
            FinishReason reason = FinishReason.from(response.getResult().getMetadata().getFinishReason());
            log.info("turn {}: the model stopped with {}", turn, reason);
            switch (reason.loopDecision()) {
                case FINISH -> {
                    var answer = converter.convert(response.getResult().getOutput().getText()).toDomain();
                    return new ResearchedAnswer(answer, consulted.articles());
                }
                case RUN_TOOLS -> history = toolCallingManager.executeToolCalls(current, response)
                        .conversationHistory();
                case FAIL -> throw new IllegalStateException("The model stopped with " + reason);
            }
        }
        throw new IllegalStateException("The model did not finish within " + maxIterations + " turns");
    }
}
