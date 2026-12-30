package io.github.alvarobem.opoagent.tutor.adapter.out.ai;

import io.github.alvarobem.opoagent.rag.application.port.in.CorpusUnavailableException;
import io.github.alvarobem.opoagent.rag.application.result.LookupArticleResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult;
import io.github.alvarobem.opoagent.rag.application.result.SearchFragmentsResult.Hit;
import io.github.alvarobem.opoagent.tutor.adapter.in.tool.ArticleTools;
import io.github.alvarobem.opoagent.tutor.adapter.out.ai.dto.CitedAnswerDto;
import io.github.alvarobem.opoagent.tutor.domain.Article;
import io.github.alvarobem.opoagent.tutor.domain.ArticleRef;
import io.github.alvarobem.opoagent.tutor.domain.ArticleSource;
import io.github.alvarobem.opoagent.tutor.domain.ModelAnswer;
import io.github.alvarobem.opoagent.tutor.domain.ResearchedAnswer;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.metadata.ChatGenerationMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.core.io.ByteArrayResource;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Stubbed model, real tools and real tool-calling manager: no API key, no network. The script plays what the model
 * answers on each turn; {@code prompts} records what it was sent.
 */
class AnthropicAnswerResearcherAdapterTests {

    private static final Hit HIT = new Hit("Ley 1/2000 de ejemplo", "3", LocalDate.of(2023, 1, 1), "BOE-TEST",
            "El plazo es de diez días.", 0, 0.5);
    private static final String SEARCH = "{\"query\":\"plazo solicitud\"}";
    private static final String FINAL_ANSWER = """
            {"answer": "Diez días.", "citations": [{"norm": "Ley 1/2000 de ejemplo", "article": "3"}]}
            """;

    private final Queue<ChatResponse> script = new LinkedList<>();
    private final List<Prompt> prompts = new ArrayList<>();

    private static ChatResponse toolCall(String name, String arguments) {
        return reply(AssistantMessage.builder().content("")
                .toolCalls(List.of(new ToolCall("call_1", "function", name, arguments))).build(), "tool_use");
    }

    private static ChatResponse text(String text, String finishReason) {
        return reply(new AssistantMessage(text), finishReason);
    }

    private static ChatResponse reply(AssistantMessage message, String finishReason) {
        return ChatResponse.builder().generations(List.of(new Generation(message,
                ChatGenerationMetadata.builder().finishReason(finishReason).build()))).build();
    }

    private AnthropicAnswerResearcherAdapter adapter(ArticleTools tools, int maxIterations) {
        ChatModel model = prompt -> {
            prompts.add(prompt);
            return script.remove();
        };
        return new AnthropicAnswerResearcherAdapter(ChatClient.builder(model).build(),
                ToolCallingManager.builder().build(), new ResearchTools(List.of(ToolCallbacks.from(tools))),
                new CitedAnswerPrompt(new ByteArrayResource("system".getBytes())),
                new BeanOutputConverter<>(CitedAnswerDto.class), maxIterations);
    }

    private static ArticleTools toolsReturning(SearchFragmentsResult found) {
        return new ArticleTools(query -> found, query -> new LookupArticleResult.NotFound(), 5);
    }

    @Test
    void callsTheToolTheModelAsksForAndFinishesOnEndTurn() {
        script.add(toolCall("search_article", SEARCH));
        script.add(text(FINAL_ANSWER, "end_turn"));
        var adapter = adapter(toolsReturning(new SearchFragmentsResult(List.of(HIT))), 6);

        ResearchedAnswer researched = adapter.research("¿plazo?");

        assertThat(researched.answer())
                .isEqualTo(new ModelAnswer("Diez días.", List.of(new ArticleRef("Ley 1/2000 de ejemplo", "3"))));
        assertThat(researched.consulted()).containsExactly(
                new Article(new ArticleSource(new ArticleRef("Ley 1/2000 de ejemplo", "3"), HIT.versionDate(), "BOE-TEST"),
                        HIT.text()));
        assertThat(prompts).hasSize(2);
    }

    @Test
    void theToolResultGoesBackToTheModelOnTheNextTurn() {
        script.add(toolCall("search_article", SEARCH));
        script.add(text(FINAL_ANSWER, "end_turn"));
        var adapter = adapter(toolsReturning(new SearchFragmentsResult(List.of(HIT))), 6);

        adapter.research("¿plazo?");

        var secondTurn = prompts.get(1).getInstructions();
        assertThat(secondTurn.getLast()).isInstanceOfSatisfying(ToolResponseMessage.class,
                message -> assertThat(message.getResponses().getFirst().responseData())
                        .contains("El plazo es de diez días."));
    }

    @Test
    void aModelThatNeverCallsAToolFinishesInOneTurnWithNothingConsulted() {
        script.add(text("""
                {"answer": "No sé.", "citations": []}
                """, "end_turn"));
        var adapter = adapter(toolsReturning(new SearchFragmentsResult(List.of())), 6);

        var researched = adapter.research("¿capital de Francia?");

        assertThat(researched.consulted()).isEmpty();
        assertThat(prompts).hasSize(1);
    }

    @Test
    void aFailedToolCallGoesBackToTheModelAsAStructuredError() {
        script.add(toolCall("search_article", SEARCH));
        script.add(text("""
                {"answer": "No pude comprobarlo.", "citations": []}
                """, "end_turn"));
        var failing = new ArticleTools(query -> {
            throw new CorpusUnavailableException("connection to 10.0.0.5 refused", new RuntimeException());
        }, query -> new LookupArticleResult.NotFound(), 5);

        var researched = adapter(failing, 6).research("¿plazo?");

        assertThat(researched.consulted()).isEmpty();
        assertThat(prompts.get(1).getInstructions().getLast()).isInstanceOfSatisfying(ToolResponseMessage.class,
                message -> assertThat(message.getResponses().getFirst().responseData())
                        .contains("\"isError\":true").contains("UNAVAILABLE").doesNotContain("10.0.0.5"));
    }

    @Test
    void doesNotParseAnAnswerThatWasCutOff() {
        script.add(text("{\"answer\": \"diez dí", "max_tokens"));
        var adapter = adapter(toolsReturning(new SearchFragmentsResult(List.of())), 6);

        assertThatThrownBy(() -> adapter.research("¿plazo?"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("MAX_TOKENS");
    }

    @Test
    void stopsAtTheIterationCapWhenTheModelKeepsAskingForTools() {
        for (int i = 0; i < 10; i++) {
            script.add(toolCall("search_article", SEARCH));
        }
        var adapter = adapter(toolsReturning(new SearchFragmentsResult(List.of(HIT))), 3);

        assertThatThrownBy(() -> adapter.research("¿plazo?"))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("3 turns");
        assertThat(prompts).hasSize(3);
    }
}
